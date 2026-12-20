package efficient.enchanting.client.planner;

import efficient.enchanting.client.EfficientEnchantingClient;
import efficient.enchanting.client.render.EeUi;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import static efficient.enchanting.client.EeText.tr;

/** Every state of the panels side by side in the world, for a look at the screenshots. */
public final class EeHudGameTest implements FabricClientGameTest {
    private static final AtomicReference<List<PlanHud.View>> SHOWN = new AtomicReference<>(List.of());
    private static final int[] WIDTHS = {212, 150, 112};

    private static PlanHud.View plan(ItemStack target, int steps, int current, int skipped, String notice) {
        var book = new ItemStack(Items.ENCHANTED_BOOK);
        List<AnvilOptimizer.Operation> operations = new ArrayList<>();
        int total = 0, max = 0;
        for (int i = 1; i <= steps; i++) {
            boolean books = i % 3 == 1 && i < steps;
            int cost = 3 + i * 3;
            operations.add(new AnvilOptimizer.Operation(i, books ? "B" + i : "T", i % 3 == 2 ? "#" + (i - 1) : "B" + (i + 1), cost,
                    books ? book : target, book, books ? book : target));
            total += cost; max = cost;
        }
        Set<Integer> done = new HashSet<>();
        for (int i = 1; i < current; i++) done.add(i);
        return new PlanHud.View(target, steps, new AnvilOptimizer.Result(Optional.of(new AnvilOptimizer.Plan(total, max, operations, skipped)), ""),
                done, current, notice, "Left Control");
    }
    private static PlanHud.View waiting(ItemStack target, int books, String error) {
        return new PlanHud.View(target, books, new AnvilOptimizer.Result(Optional.empty(), error), Set.of(), 0, "", "Left Control");
    }

    @Override public void runTest(ClientGameTestContext context) {
        // No fabric event can unregister a HUD element, so it stays behind with nothing to show.
        context.runOnClient(mc -> HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("efficient-enchanting-gametest", "states"), new StatesHud()));
        try (var world = context.worldBuilder().create()) {
            context.runOnClient(mc -> { mc.getWindow().setWindowed(1280, 720); mc.options.guiScale().set(2); mc.resizeGui(); });
            context.waitTicks(10);
            var sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamageValue(700);
            shot(context, "states-waiting", waiting(ItemStack.EMPTY, 2, ""), waiting(sword, 0, ""), waiting(sword, 3, tr("error.no_order", 40)));
            shot(context, "states-plan", plan(sword, 5, 3, 0, ""), plan(sword, 5, 3, 1, ""), plan(sword, 5, 3, 2, tr("error.empty_slot")));
            shot(context, "states-long", plan(sword, 12, 1, 0, ""), plan(sword, 12, 10, 1, ""), plan(sword, 12, 6, 2, ""));
            SHOWN.set(List.of());
        }
        EfficientEnchantingClient.LOGGER.info("[EE HUD TEST] PASS: every panel state was drawn at widths {}.", Arrays.toString(WIDTHS));
    }
    private static void shot(ClientGameTestContext context, String name, PlanHud.View... views) {
        SHOWN.set(List.of(views));
        context.waitTicks(3);
        context.takeScreenshot(name);
    }

    private static final class StatesHud extends efficient.enchanting.client.render.HudElementBase {
        @Override protected void extractHud(net.minecraft.client.gui.GuiGraphicsExtractor g) {
            int x = EeUi.MARGIN;
            for (int i = 0; i < SHOWN.get().size(); i++) {
                PlanHud.render(g, net.minecraft.client.Minecraft.getInstance().font, SHOWN.get().get(i), x, EeUi.MARGIN, WIDTHS[i],
                        g.guiHeight() - 120, EeUi.HUD, 1, -1, -1);
                x += WIDTHS[i] + EeUi.GAP;
            }
        }
    }
}
