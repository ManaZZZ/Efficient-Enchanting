package efficient.enchanting.client.planner;

import efficient.enchanting.client.EfficientEnchantingClient;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.*;
import java.util.*;

/** Every step of many random plans must cost and make exactly what this version's own anvil says. */
public final class EeOptimizerGameTest implements FabricClientGameTest {
    private static final int SELECTIONS = 600;
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) { context.runOnClient(EeOptimizerGameTest::compare); }
    }
    private static void compare(Minecraft mc) {
        var enchantments = mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().toList();
        var targets = List.of(Items.DIAMOND_SWORD, Items.NETHERITE_PICKAXE, Items.BOW, Items.TRIDENT, Items.IRON_BOOTS, Items.DIAMOND_HELMET, Items.FISHING_ROD);
        var random = new Random(26);
        int plans = 0, steps = 0, skipped = 0;
        for (int i = 0; i < SELECTIONS; i++) {
            var target = new ItemStack(targets.get(random.nextInt(targets.size())));
            target.set(DataComponents.REPAIR_COST, (1 << random.nextInt(3)) - 1);
            // Mostly enchantments that fit; a random one now and then must be priced like in vanilla too.
            var fitting = enchantments.stream().filter(e -> e.value().canEnchant(target)).toList();
            List<ItemStack> books = new ArrayList<>();
            for (int count = 1 + random.nextInt(5); books.size() < count; ) {
                var book = new ItemStack(Items.ENCHANTED_BOOK);
                for (int n = 1 + random.nextInt(2); n > 0; n--) {
                    var pool = random.nextInt(6) == 0 ? enchantments : fitting;
                    var enchantment = pool.get(random.nextInt(pool.size()));
                    book.enchant(enchantment, 1 + random.nextInt(enchantment.value().getMaxLevel()));
                }
                book.set(DataComponents.REPAIR_COST, (1 << random.nextInt(3)) - 1);
                books.add(book);
            }
            var plan = AnvilOptimizer.optimize(target, books).plan().orElse(null);
            if (plan == null) continue;
            plans++;
            skipped += plan.skippedEnchantments() > 0 ? 1 : 0;
            check(plan.operations().stream().mapToInt(AnvilOptimizer.Operation::cost).sum() == plan.totalCost(), "Steps do not add up to the total");
            for (var step : plan.operations()) {
                steps++;
                var anvil = new AnvilMenu(0, mc.player.getInventory());
                anvil.getSlot(0).set(step.leftStack().copy());
                anvil.getSlot(1).set(step.rightStack().copy());
                anvil.createResult();
                check(anvil.getCost() == step.cost() && ItemStack.matches(anvil.getSlot(2).getItem(), step.resultStack()),
                        "Selection " + i + ", step " + step.number() + ": planned " + step.cost() + " for " + step.resultStack()
                                + ", but the anvil wants " + anvil.getCost() + " for " + anvil.getSlot(2).getItem());
            }
        }
        check(plans > SELECTIONS / 3 && skipped > 0, "Too few plans to mean anything: " + plans + ", " + skipped + " with a skipped enchantment");
        EfficientEnchantingClient.LOGGER.info("[EE OPTIMIZER TEST] PASS: {} plans, {} steps match the vanilla anvil.", plans, steps);
    }
}
