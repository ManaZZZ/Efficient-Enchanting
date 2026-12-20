package efficient.enchanting.client.planner;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import static efficient.enchanting.client.EeText.tr;

/**
 * Exhaustively searches all legal binary anvil trees for a target and a set of
 * enchanted books. States that have identical enchantments and prior-work
 * penalties are equivalent for every future operation, so only the cheapest
 * plan for each such state needs to be retained.
 */
public final class AnvilOptimizer {
    public static final int MAX_BOOKS = 12;
    private static final int ANVIL_LIMIT = 40;

    private AnvilOptimizer() {
    }

    public static Result optimize(ItemStack target, List<ItemStack> books) {
        if (target.isEmpty() || !EnchantmentHelper.canStoreEnchantments(target) || target.is(Items.ENCHANTED_BOOK)) {
            return Result.failure(tr("error.not_enchantable"));
        }
        if (books.isEmpty()) {
            return Result.failure(tr("error.empty_book"));
        }
        if (books.size() > MAX_BOOKS) {
            return Result.failure(tr("error.too_many", MAX_BOOKS));
        }

        int stateCount = 1 << books.size();
        List<Map<StateKey, Node>> bookPlans = new ArrayList<>(stateCount);
        List<Map<StateKey, Node>> targetPlans = new ArrayList<>(stateCount);
        for (int i = 0; i < stateCount; i++) {
            bookPlans.add(new HashMap<>());
            targetPlans.add(new HashMap<>());
        }

        Set<Holder<Enchantment>> selectedEnchantments = new HashSet<>();
        for (int i = 0; i < books.size(); i++) {
            ItemStack book = books.get(i).copyWithCount(1);
            ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(book);
            if (!book.is(Items.ENCHANTED_BOOK) || enchantments.isEmpty()) {
                return Result.failure(tr("error.empty_book"));
            }
            selectedEnchantments.addAll(enchantments.keySet());
            Node leaf = Node.leaf(new ItemState(book, true), i + 1);
            putBest(bookPlans.get(1 << i), leaf);
        }

        for (int mask = 1; mask < stateCount; mask++) {
            if (Integer.bitCount(mask) < 2) {
                continue;
            }
            for (int leftMask = (mask - 1) & mask; leftMask != 0; leftMask = (leftMask - 1) & mask) {
                int rightMask = mask ^ leftMask;
                if (rightMask == 0) {
                    continue;
                }
                for (Node left : bookPlans.get(leftMask).values()) {
                    for (Node right : bookPlans.get(rightMask).values()) {
                        Optional<Node> combined = combine(left, right);
                        if (combined.isPresent()) {
                            putBest(bookPlans.get(mask), combined.orElseThrow());
                        }
                    }
                }
            }
        }

        Node targetLeaf = Node.leaf(new ItemState(target.copyWithCount(1), false), 0);
        putBest(targetPlans.get(0), targetLeaf);
        for (int mask = 1; mask < stateCount; mask++) {
            for (int rightMask = mask; rightMask != 0; rightMask = (rightMask - 1) & mask) {
                int leftMask = mask ^ rightMask;
                for (Node left : targetPlans.get(leftMask).values()) {
                    for (Node right : bookPlans.get(rightMask).values()) {
                        Optional<Node> combined = combine(left, right);
                        if (combined.isPresent()) {
                            putBest(targetPlans.get(mask), combined.orElseThrow());
                        }
                    }
                }
            }
        }

        Node best = null;
        for (Node candidate : targetPlans.get(stateCount - 1).values()) {
            if (isBetter(candidate, best)) {
                best = candidate;
            }
        }
        if (best == null) {
            return Result.failure(tr("error.no_order", ANVIL_LIMIT));
        }

        List<Operation> operations = new ArrayList<>();
        emitOperations(best, operations);
        Set<Holder<Enchantment>> missing = new HashSet<>(selectedEnchantments);
        missing.removeAll(EnchantmentHelper.getEnchantmentsForCrafting(best.state.stack()).keySet());
        return Result.success(new Plan(best.totalCost, best.maxOperationCost, List.copyOf(operations), missing.size()));
    }

    private static Optional<Node> combine(Node left, Node right) {
        if (!right.state.book()) {
            return Optional.empty();
        }

        ItemStack input = left.state.stack();
        ItemStack addition = right.state.stack();
        if (input.isEmpty() || addition.isEmpty() || !EnchantmentHelper.canStoreEnchantments(input)) {
            return Optional.empty();
        }

        ItemStack result = input.copyWithCount(1);
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(result));
        long tax = (long) input.getOrDefault(DataComponents.REPAIR_COST, 0)
            + addition.getOrDefault(DataComponents.REPAIR_COST, 0);
        int price = 0;
        boolean usingBook = addition.has(DataComponents.STORED_ENCHANTMENTS);
        boolean anyCompatible = false;
        boolean anyIncompatible = false;

        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(addition).entrySet()) {
            Holder<Enchantment> enchantmentHolder = entry.getKey();
            int currentLevel = enchantments.getLevel(enchantmentHolder);
            int addedLevel = entry.getIntValue();
            int resultLevel = currentLevel == addedLevel ? addedLevel + 1 : Math.max(addedLevel, currentLevel);
            Enchantment enchantment = enchantmentHolder.value();
            boolean compatible = enchantment.canEnchant(input) || input.is(Items.ENCHANTED_BOOK);

            for (Holder<Enchantment> existing : enchantments.keySet()) {
                if (!existing.equals(enchantmentHolder) && !Enchantment.areCompatible(enchantmentHolder, existing)) {
                    compatible = false;
                    price++;
                }
            }

            if (!compatible) {
                anyIncompatible = true;
                continue;
            }

            anyCompatible = true;
            resultLevel = Math.min(resultLevel, enchantment.getMaxLevel());
            enchantments.set(enchantmentHolder, resultLevel);
            int fee = enchantment.getAnvilCost();
            if (usingBook) {
                fee = Math.max(1, fee / 2);
            }
            price += fee * resultLevel;
        }

        if ((anyIncompatible && !anyCompatible) || price <= 0) {
            return Optional.empty();
        }

        long operationCostLong = Math.min(Integer.MAX_VALUE, tax + price);
        if (operationCostLong >= ANVIL_LIMIT) {
            return Optional.empty();
        }
        int operationCost = (int) operationCostLong;
        int repairCost = Math.max(
            result.getOrDefault(DataComponents.REPAIR_COST, 0),
            addition.getOrDefault(DataComponents.REPAIR_COST, 0)
        );
        result.set(DataComponents.REPAIR_COST, AnvilMenu.calculateIncreasedRepairCost(repairCost));
        EnchantmentHelper.setEnchantments(result, enchantments.toImmutable());

        return Optional.of(Node.combine(new ItemState(result, left.state.book()), left, right, operationCost));
    }

    private static void putBest(Map<StateKey, Node> plans, Node candidate) {
        StateKey key = StateKey.of(candidate.state);
        Node current = plans.get(key);
        if (isBetter(candidate, current)) {
            plans.put(key, candidate);
        }
    }

    private static boolean isBetter(Node candidate, Node current) {
        if (current == null) {
            return true;
        }
        if (candidate.totalCost != current.totalCost) {
            return candidate.totalCost < current.totalCost;
        }
        if (candidate.maxOperationCost != current.maxOperationCost) {
            return candidate.maxOperationCost < current.maxOperationCost;
        }
        return candidate.orderKey.compareTo(current.orderKey) < 0;
    }

    private static String emitOperations(Node node, List<Operation> operations) {
        if (node.isLeaf()) {
            return node.leafIndex == 0 ? "T" : "B" + node.leafIndex;
        }
        String left = emitOperations(node.left, operations);
        String right = emitOperations(node.right, operations);
        int number = operations.size() + 1;
        operations.add(new Operation(
            number,
            left,
            right,
            node.operationCost,
            node.left.state.stack().copy(),
            node.right.state.stack().copy(),
            node.state.stack().copy()
        ));
        return node.state.book() ? "#" + number : "T";
    }

    public record Result(Optional<Plan> plan, String error) {
        /** Nothing to calculate yet, which is not an error. */
        static final Result NONE = new Result(Optional.empty(), "");

        private static Result success(Plan plan) {
            return new Result(Optional.of(plan), "");
        }

        private static Result failure(String error) {
            return new Result(Optional.empty(), error);
        }
    }

    public record Plan(int totalCost, int maxOperationCost, List<Operation> operations, int skippedEnchantments) {
    }

    public record Operation(
        int number,
        String left,
        String right,
        int cost,
        ItemStack leftStack,
        ItemStack rightStack,
        ItemStack resultStack
    ) {
        /** The label of the result, as later steps refer to it. */
        String output() {
            return resultStack.is(Items.ENCHANTED_BOOK) ? "#" + number : "T";
        }
    }

    private record ItemState(ItemStack stack, boolean book) {
    }

    private record StateKey(boolean book, int repairCost, Map<Holder<Enchantment>, Integer> enchantments) {
        private static StateKey of(ItemState state) {
            Map<Holder<Enchantment>, Integer> levels = new HashMap<>();
            for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(state.stack()).entrySet()) {
                levels.put(entry.getKey(), entry.getIntValue());
            }
            return new StateKey(
                state.book(),
                state.stack().getOrDefault(DataComponents.REPAIR_COST, 0),
                Map.copyOf(levels)
            );
        }
    }

    private static final class Node {
        private final ItemState state;
        private final int totalCost;
        private final int maxOperationCost;
        private final int operationCost;
        private final Node left;
        private final Node right;
        private final int leafIndex;
        private final String orderKey;

        private Node(
            ItemState state,
            int totalCost,
            int maxOperationCost,
            int operationCost,
            Node left,
            Node right,
            int leafIndex,
            String orderKey
        ) {
            this.state = state;
            this.totalCost = totalCost;
            this.maxOperationCost = maxOperationCost;
            this.operationCost = operationCost;
            this.left = left;
            this.right = right;
            this.leafIndex = leafIndex;
            this.orderKey = orderKey;
        }

        private static Node leaf(ItemState state, int leafIndex) {
            String key = leafIndex == 0 ? "T" : String.format("B%02d", leafIndex);
            return new Node(state, 0, 0, 0, null, null, leafIndex, key);
        }

        private static Node combine(ItemState state, Node left, Node right, int operationCost) {
            return new Node(
                state,
                left.totalCost + right.totalCost + operationCost,
                Math.max(operationCost, Math.max(left.maxOperationCost, right.maxOperationCost)),
                operationCost,
                left,
                right,
                -1,
                "(" + left.orderKey + ">" + right.orderKey + ")"
            );
        }

        private boolean isLeaf() {
            return left == null;
        }
    }
}
