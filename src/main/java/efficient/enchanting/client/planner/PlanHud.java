package efficient.enchanting.client.planner;

import efficient.enchanting.client.render.EeUi;
import efficient.enchanting.client.render.HudItems;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.*;

import static efficient.enchanting.client.EeText.tr;
import static efficient.enchanting.client.render.EeUi.*;

/** Two panels, "Target" above "Anvil steps", drawn the same way beside a container and in the world. */
final class PlanHud {
    /** Below this width, labels would no longer fit even on top of the icons. */
    static final int MIN_WIDTH = 112;
    private static final int ICON = 16, LABELLED = 36, SEPARATOR = 5;
    private static final float DONE = 0.4f;
    private static final Map<Item, ItemStack> ICONS = new IdentityHashMap<>();
    private PlanHud() {}

    record View(ItemStack target, int books, AnvilOptimizer.Result result, Set<Integer> completed, int currentStep,
                String notice, String markKey) {
        List<AnvilOptimizer.Operation> operations() { return result.plan().map(AnvilOptimizer.Plan::operations).orElse(List.of()); }
        boolean failed() { return !target.isEmpty() && books > 0 && result.plan().isEmpty(); }
    }

    private static ItemStack icon(Item item) { return ICONS.computeIfAbsent(item, ItemStack::new); }

    static int stepsHeight(int rows) { return 26 + rows * ROW; }

    /** @param solid opacity of the frames; {@code opacity} fades everything. A mouse at -1 shows no tooltips. */
    static void render(GuiGraphicsExtractor g, Font font, View view, int x, int y, int width, int height,
                       float solid, float opacity, int mx, int my) {
        int bottom = renderTarget(g, font, view, x, y, width, solid, opacity, mx, my);
        int count = view.operations().size();
        int visible = Math.min(count, (y + height - bottom - GAP - stepsHeight(0)) / ROW);
        if (visible > 0) renderSteps(g, font, view, x, bottom + GAP, width, visible, solid, opacity, mx, my);
    }

    private static int renderTarget(GuiGraphicsExtractor g, Font font, View view, int x, int y, int width,
                                    float solid, float opacity, int mx, int my) {
        var plan = view.result().plan().orElse(null);
        List<FormattedCharSequence> problems = new ArrayList<>();
        for (String problem : problems(view)) problems.addAll(font.split(Component.literal(problem), width - 2 * PAD));
        int lines = view.books() > 0 ? 3 : 2, height = 29 + lines * ROW;
        int total = problems.isEmpty() ? height : height + 4 + problems.size() * 10;
        panel(g, x, y, width, total, solid * opacity);

        HudItems.render(g, view.target().isEmpty() ? icon(Items.ENCHANTED_BOOK) : view.target(), x + 7, y + 5, opacity);
        if (opacity >= 1) g.itemDecorations(font, view.target(), x + 7, y + 5);
        text(g, font, tr("hud.target"), x + 29, y + 9, width - 37, TEXT, opacity, mx, my);
        String name = view.target().isEmpty() ? tr("hud.no_target") : view.target().getHoverName().getString();
        text(g, font, name, x + PAD, y + 27, width - 2 * PAD, TEXT, opacity, mx, my);

        if (plan != null) {
            String cost = String.valueOf(plan.totalCost());
            int costX = x + width - 27 - font.width(cost);
            int room = costX - x - PAD - 4, steps = view.operations().size();
            text(g, font, shorter(font, room, tr("hud.step", view.currentStep(), steps), tr("hud.step_short", view.currentStep(), steps)),
                    x + PAD, y + 43, room, ACCENT, opacity, mx, my);
            text(g, font, cost, costX, y + 43, font.width(cost), TEXT, opacity, -1, -1);
            HudItems.render(g, icon(Items.EXPERIENCE_BOTTLE), x + width - 24, y + 38, opacity);
            if (over(mx, my, costX, y + 38, x + width - PAD - costX, ICON)) tooltip(g, font, tr("hud.total_hint"), mx, my);
        } else {
            String status = view.target().isEmpty() ? tr("hud.mark_item", view.markKey())
                    : view.books() == 0 ? tr("hud.mark_books", view.markKey()) : tr("hud.no_order");
            text(g, font, status, x + PAD, y + 43, width - 2 * PAD, MUTED, opacity, mx, my);
        }
        if (view.books() > 0) {
            String books = tr(view.books() == 1 ? "hud.book" : "hud.books", view.books());
            String largest = plan == null ? "" : shorter(font, width - PAD - font.width(books) - 14,
                    tr("hud.max_step", plan.maxOperationCost()), tr("hud.max_short", plan.maxOperationCost()));
            int largestX = x + width - 10 - font.width(largest);
            text(g, font, books, x + PAD, y + 59, largestX - x - PAD - 4, MUTED, opacity, mx, my);
            if (plan != null) text(g, font, largest, largestX, y + 59, font.width(largest), MUTED, opacity, -1, -1);
        }
        for (int i = 0; i < problems.size(); i++)
            g.text(font, problems.get(i), x + PAD, y + height - 2 + i * 10, alpha(WARNING, opacity), true);
        return y + total;
    }

    private static List<String> problems(View view) {
        List<String> problems = new ArrayList<>();
        if (!view.notice().isEmpty()) problems.add(view.notice());
        if (view.failed()) problems.add(view.result().error());
        int skipped = view.result().plan().map(AnvilOptimizer.Plan::skippedEnchantments).orElse(0);
        if (skipped > 0) problems.add(tr(skipped == 1 ? "hud.skipped_one" : "hud.skipped", skipped));
        return problems;
    }

    private static void renderSteps(GuiGraphicsExtractor g, Font font, View view, int x, int y, int width, int visible,
                                    float solid, float opacity, int mx, int my) {
        var operations = view.operations();
        int start = windowStart(operations.size(), visible, view.currentStep());
        panel(g, x, y, width, stepsHeight(visible), solid * opacity);
        HudItems.render(g, icon(Items.ANVIL), x + 7, y + 5, opacity);
        text(g, font, visible == operations.size() ? tr("hud.steps") : shorter(font, width - 56,
                tr("hud.steps_range", start + 1, start + visible, operations.size()), tr("hud.steps_short", start + 1, start + visible, operations.size())), x + 29, y + 9, width - 56, TEXT, opacity, mx, my);
        HudItems.render(g, icon(Items.EXPERIENCE_BOTTLE), x + width - 24, y + 5, opacity);
        if (over(mx, my, x + width - 24, y + 5, ICON, ICON)) tooltip(g, font, tr("hud.cost_hint"), mx, my);
        else if (over(mx, my, x + 7, y + 5, ICON, ICON)) tooltip(g, font, tr("hud.order_hint"), mx, my);

        int firstX = x + 22, pitch = Math.min(54, (width - 48) / 3);
        // Too narrow for labels beside the icons: put them on top, like an item count.
        boolean beside = pitch >= LABELLED + SEPARATOR;
        int gap = (beside ? LABELLED : ICON) + (pitch - (beside ? LABELLED : ICON) - SEPARATOR) / 2;
        for (int i = 0; i < visible; i++) {
            var step = operations.get(start + i);
            int ry = y + 27 + i * ROW;
            boolean current = step.number() == view.currentStep(), done = view.completed().contains(step.number());
            float row = done ? opacity * DONE : opacity;
            if (current) g.fill(x + 3, ry - 3, x + 4, ry + 10, alpha(ACCENT, 0.7f * opacity));
            text(g, font, String.valueOf(step.number()), x + PAD, ry, 14, current ? ACCENT : MUTED, row, -1, -1);
            operand(g, font, step.leftStack(), step.left(), firstX, ry, beside, row);
            text(g, font, "+", firstX + gap, ry, SEPARATOR + 1, MUTED, row, -1, -1);
            operand(g, font, step.rightStack(), step.right(), firstX + pitch, ry, beside, row);
            text(g, font, "=", firstX + pitch + gap, ry, SEPARATOR + 1, MUTED, row, -1, -1);
            operand(g, font, step.resultStack(), step.output(), firstX + 2 * pitch, ry, beside, row);
            String cost = String.valueOf(step.cost());
            text(g, font, cost, x + width - 10 - font.width(cost), ry, font.width(cost), current ? TEXT : MUTED, row, -1, -1);
        }
    }

    private static void operand(GuiGraphicsExtractor g, Font font, ItemStack stack, String label, int x, int y, boolean beside, float opacity) {
        HudItems.render(g, stack, x, y - 4, opacity);
        int color = SelectionController.labelColor(label);
        if (beside) text(g, font, label, x + 18, y, font.width(label), color, opacity, -1, -1);
        else text(g, font, label, x + ICON + 1 - font.width(label), y + 4, font.width(label), color, opacity, -1, -1);
    }

    /** Keeps the current step in view, and the one before it where there is room. */
    static int windowStart(int count, int visible, int currentStep) {
        if (visible <= 0) return 0;
        int current = Math.max(0, currentStep - 1);
        return Math.clamp(current - (visible == 1 ? 0 : 1), 0, Math.max(0, count - visible));
    }

    private static String shorter(Font font, int width, String normal, String compact) { return font.width(normal) <= width ? normal : compact; }

    /** Shortened text stays available in full on hover. */
    private static void text(GuiGraphicsExtractor g, Font font, String value, int x, int y, int width, int color, float opacity, int mx, int my) {
        g.text(font, fit(font, value, width), x, y, alpha(color, opacity), true);
        if (font.width(value) > width && over(mx, my, x, y, width, 10)) tooltip(g, font, value, mx, my);
    }
}
