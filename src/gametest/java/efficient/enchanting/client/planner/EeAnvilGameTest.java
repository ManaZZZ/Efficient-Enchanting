package efficient.enchanting.client.planner;

import com.mojang.blaze3d.platform.InputConstants;
import efficient.enchanting.client.EfficientEnchantingClient;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.block.Blocks;
import java.util.*;

import static efficient.enchanting.client.EfficientEnchantingClient.SELECTION_CONTROLLER;

/** A player's whole session with a real mouse and keyboard: mark in the inventory, then follow the plan on a real anvil. */
public final class EeAnvilGameTest implements FabricClientGameTest {
    private static final List<Map.Entry<ResourceKey<Enchantment>, Integer>> BOOKS = List.of(Map.entry(Enchantments.SHARPNESS, 5),
            Map.entry(Enchantments.UNBREAKING, 3), Map.entry(Enchantments.MENDING, 1), Map.entry(Enchantments.LOOTING, 3), Map.entry(Enchantments.FIRE_ASPECT, 2));
    private ClientGameTestContext context;
    private TestServerContext server;

    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    private static ServerPlayer player(MinecraftServer server) { return server.getPlayerList().getPlayers().getFirst(); }

    @Override public void runTest(ClientGameTestContext context) {
        this.context = context;
        try (var world = context.worldBuilder().create()) {
            server = world.getServer();
            window(1280, 720);
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @a");
            server.runCommand("experience set @a 100 levels");
            session(false);
            session(true);
            marking();
        }
        context.waitTicks(5);
        check(!context.computeOnClient(mc -> SELECTION_CONTROLLER.active()), "The plan survived leaving the world");
        EfficientEnchantingClient.LOGGER.info("[EE ANVIL TEST] PASS: marked by mouse, crafted on a real anvil, levels and enchantments as planned.");
    }

    /** @param shift take results with shift-click, which empties the stack before the game reports it */
    private void session(boolean shift) {
        hand();
        mark();
        var plan = context.computeOnClient(mc -> SELECTION_CONTROLLER.view().result().plan().orElseThrow());
        check(plan.operations().size() == BOOKS.size(), "Expected one step per book");
        if (!shift) screenshots("inventory");
        context.setScreen(() -> null);
        context.waitTicks(10);
        if (!shift) screenshots("world");

        openAnvil();
        int levels = context.computeOnClient(mc -> mc.player.experienceLevel);
        for (var step : plan.operations()) {
            check(context.computeOnClient(mc -> SELECTION_CONTROLLER.view().currentStep()) == step.number(), "Wrong current step before step " + step.number());
            if (!shift && step.number() == 3) screenshots("anvil");
            if (shift) {
                shiftClick(labelled(step.left()));
                shiftClick(labelled(step.right()));
            } else {
                click(labelled(step.left()));
                click(menu -> menu.getSlot(AnvilMenu.INPUT_SLOT));
                click(labelled(step.right()));
                click(menu -> menu.getSlot(AnvilMenu.ADDITIONAL_SLOT));
            }
            context.waitFor(mc -> menu(mc).getSlot(AnvilMenu.RESULT_SLOT).hasItem());
            int cost = context.computeOnClient(mc -> ((AnvilMenu) menu(mc)).getCost());
            check(cost == step.cost(), "Step " + step.number() + " costs " + cost + " instead of " + step.cost());
            if (shift) shiftClick(menu -> menu.getSlot(AnvilMenu.RESULT_SLOT));
            else {
                click(menu -> menu.getSlot(AnvilMenu.RESULT_SLOT));
                click(menu -> menu.slots.stream().filter(s -> s.index > AnvilMenu.RESULT_SLOT && !s.hasItem()).findFirst().orElseThrow());
            }
            context.waitTicks(3);
            check(context.computeOnClient(mc -> menu(mc).getCarried().isEmpty()), "The result of step " + step.number() + " was not put away");
        }
        check(!context.computeOnClient(mc -> SELECTION_CONTROLLER.active()), "Finishing the plan did not clear it");
        int spent = levels - context.computeOnClient(mc -> mc.player.experienceLevel);
        check(spent == plan.totalCost(), "Spent " + spent + " levels instead of " + plan.totalCost());
        check(server.computeOnServer(mc -> {
            var inventory = player(mc).getInventory();
            for (int i = 0; i < 36; i++) if (inventory.getItem(i).is(Items.DIAMOND_SWORD)) {
                var made = EnchantmentHelper.getEnchantmentsForCrafting(inventory.getItem(i));
                return made.size() == BOOKS.size() && made.entrySet().stream().allMatch(e -> BOOKS.stream()
                        .anyMatch(b -> e.getKey().is(b.getKey()) && b.getValue() == e.getIntValue()));
            }
            return false;
        }), "The server's sword does not have every enchantment");
        context.setScreen(() -> null);
        context.waitTicks(2);
    }

    /** Clicks that must not change the plan, and unmarking. */
    private void marking() {
        hand();
        mark();
        hold(true);
        click(menu -> menu.slots.stream().filter(s -> s.index >= 9 && !s.hasItem()).findFirst().orElseThrow());
        hold(false);
        check(context.computeOnClient(mc -> SELECTION_CONTROLLER.view().result().plan().isPresent() && !SELECTION_CONTROLLER.view().notice().isEmpty()),
                "Clicking an empty slot must say so and keep the plan");
        hold(true);
        for (int i = BOOKS.size(); i > 0; i--) click(labelled("B" + i));
        check(context.computeOnClient(mc -> SELECTION_CONTROLLER.active() && SELECTION_CONTROLLER.view().books() == 0), "Books stayed marked");
        click(labelled("T"));
        hold(false);
        check(!context.computeOnClient(mc -> SELECTION_CONTROLLER.active()), "The target stayed marked");
        // One mark is left to see whether it goes with the world.
        hold(true);
        click(menu -> menu.slots.stream().filter(s -> s.getItem().is(Items.DIAMOND_SWORD)).findFirst().orElseThrow());
        hold(false);
        check(context.computeOnClient(mc -> SELECTION_CONTROLLER.active()), "The target was not marked again");
        context.setScreen(() -> null);
    }

    private void hand() {
        server.runOnServer(mc -> {
            var inventory = player(mc).getInventory();
            inventory.clearContent();
            inventory.setItem(9, new ItemStack(Items.DIAMOND_SWORD));
            var registry = mc.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            for (int i = 0; i < BOOKS.size(); i++) {
                var book = new ItemStack(Items.ENCHANTED_BOOK);
                book.enchant(registry.getOrThrow(BOOKS.get(i).getKey()), BOOKS.get(i).getValue());
                inventory.setItem(11 + i, book);
            }
        });
        context.waitFor(mc -> mc.player.getInventory().getItem(10 + BOOKS.size()).is(Items.ENCHANTED_BOOK));
    }
    private void mark() {
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitForScreen(InventoryScreen.class);
        hold(true);
        click(menu -> menu.slots.stream().filter(s -> s.getItem().is(Items.DIAMOND_SWORD)).findFirst().orElseThrow());
        for (int i = 0; i < BOOKS.size(); i++) {
            int skip = i;
            click(menu -> menu.slots.stream().filter(s -> s.getItem().is(Items.ENCHANTED_BOOK)).skip(skip).findFirst().orElseThrow());
        }
        hold(false);
        check(context.computeOnClient(mc -> menu(mc).getCarried().isEmpty()), "Marking moved an item");
        check(context.computeOnClient(mc -> SELECTION_CONTROLLER.markers(menu(mc)).size()) == 1 + BOOKS.size(), "Not every item is marked");
    }
    private void openAnvil() {
        server.runOnServer(mc -> {
            var player = player(mc);
            var level = mc.overworld();
            var pos = player.blockPosition().east(2);
            level.setBlockAndUpdate(pos, Blocks.ANVIL.defaultBlockState());
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new AnvilMenu(id, inventory, ContainerLevelAccess.create(level, pos)), Component.literal("Anvil")));
        });
        context.waitForScreen(AnvilScreen.class);
        context.waitTicks(2);
    }

    private void hold(boolean down) {
        if (down) context.getInput().holdKey(EfficientEnchantingClient.MARK_ITEM_KEY); else context.getInput().releaseKey(EfficientEnchantingClient.MARK_ITEM_KEY);
    }
    private static AbstractContainerMenu menu(Minecraft mc) { return mc.player.containerMenu; }
    private interface Find { Slot in(AbstractContainerMenu menu); }
    /** Like the player, finds an item by the label drawn on it. */
    private static Find labelled(String label) {
        return menu -> SELECTION_CONTROLLER.markers(menu).entrySet().stream().filter(e -> e.getValue().equals(label)).map(Map.Entry::getKey)
                .findFirst().orElseThrow(() -> new AssertionError("Nothing in view is labelled " + label));
    }
    private void click(Find find) {
        point(find);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
    }
    /** The test API's own clicks never carry a modifier key. */
    private void shiftClick(Find find) {
        double[] at = point(find);
        context.runOnClient(mc -> {
            var screen = efficient.enchanting.client.compat.ClientCompat.screen(mc);
            double scale = mc.getWindow().getGuiScale();
            var event = new MouseButtonEvent(at[0] / scale, at[1] / scale, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOD_SHIFT));
            screen.mouseClicked(event, false);
            screen.mouseReleased(event);
        });
        context.waitTicks(2);
    }
    private double[] point(Find find) {
        double[] at = context.computeOnClient(mc -> {
            var screen = (AbstractContainerScreen<?>) efficient.enchanting.client.compat.ClientCompat.screen(mc);
            var slot = find.in(screen.getMenu());
            double scale = mc.getWindow().getGuiScale();
            return new double[] {(position(screen, "leftPos") + slot.x + 8) * scale, (position(screen, "topPos") + slot.y + 8) * scale};
        });
        context.getInput().setCursorPos(at[0], at[1]);
        context.waitTick();
        return at;
    }
    private static int position(AbstractContainerScreen<?> screen, String name) {
        try {
            var field = AbstractContainerScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(screen);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private void window(int width, int height) {
        context.runOnClient(mc -> { mc.getWindow().setWindowed(width, height); mc.options.guiScale().set(2); mc.resizeGui(); });
        context.waitTicks(8);
    }
    /** At the size of the predictor's own pictures, Minecraft's default window and the smallest GUI it supports. */
    private void screenshots(String name) {
        for (int[] size : new int[][] {{854, 480}, {640, 480}, {1280, 720}}) {
            window(size[0], size[1]);
            context.getInput().setCursorPos(2, 2);
            context.waitTicks(3);
            context.takeScreenshot(name + "-" + size[0]);
        }
    }
}
