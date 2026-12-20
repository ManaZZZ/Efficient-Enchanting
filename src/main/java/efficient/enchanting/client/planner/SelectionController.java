package efficient.enchanting.client.planner;

import efficient.enchanting.client.EfficientEnchantingClient;
import efficient.enchanting.client.render.EeUi;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import java.util.*;

import static efficient.enchanting.client.EeText.tr;

/** Holds the client-only selection, its calculation and progress, and places the panels on screen. */
public final class SelectionController {
    /** The target uses the accent like every match in the shared design. Books avoid green, amber and red, which have a meaning. */
    private static final int[] BOOK_COLORS = {
        0xFF35D8FF, 0xFFFF9D57, 0xFFF06CFF, 0xFFFFF07A, 0xFF6E8BFF, 0xFF4BE0D0,
        0xFFB789FF, 0xFFE5E9F5, 0xFFFF70B8, 0xFF3FA7C0, 0xFFD8B48A, 0xFF9BB7FF
    };
    private static final int COMBINED_BOOK_COLOR = 0xFFC9A2FF;
    private static final long NOTICE_NANOS = 3_000_000_000L;

    private final Set<Slot> bookSlots = new LinkedHashSet<>();
    private Slot targetSlot;
    private AbstractContainerMenu ownerScope;
    private ItemStack displayedTarget = ItemStack.EMPTY;
    private List<ItemStack> displayedBooks = List.of();
    private final Set<Integer> completedSteps = new HashSet<>();
    private AnvilOptimizer.Result result = AnvilOptimizer.Result.NONE;
    private String notice = "";
    private long noticeEnd;

    public boolean toggle(AbstractContainerMenu scope, Slot slot) {
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return refuse(scope, "error.empty_slot");
        boolean book = stack.is(Items.ENCHANTED_BOOK);
        if (book && EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty()) return refuse(scope, "error.empty_book");
        if (!book && !EnchantmentHelper.canStoreEnchantments(stack)) return refuse(scope, "error.not_enchantable");
        if (ownerScope != scope) { clear(); ownerScope = scope; }
        if (!book) targetSlot = targetSlot == slot ? null : slot;
        else if (!bookSlots.remove(slot)) bookSlots.add(slot);
        recalculate();
        return true;
    }

    /** Says why the click did nothing; the plan itself stays. */
    private boolean refuse(AbstractContainerMenu scope, String reason) {
        if (ownerScope == scope) { notice = tr(reason); noticeEnd = System.nanoTime() + NOTICE_NANOS; }
        return false;
    }

    /** Whether anything is marked, and so whether there is something to show. */
    public boolean active() { return targetSlot != null || !bookSlots.isEmpty(); }

    private void recalculate() {
        completedSteps.clear();
        notice = "";
        displayedTarget = targetSlot == null ? ItemStack.EMPTY : targetSlot.getItem().copy();
        displayedBooks = bookSlots.stream().map(slot -> slot.getItem().copy()).toList();
        result = targetSlot == null || displayedBooks.isEmpty() ? AnvilOptimizer.Result.NONE
                : AnvilOptimizer.optimize(displayedTarget.copy(), displayedBooks.stream().map(ItemStack::copy).toList());
    }

    public void clear() {
        ownerScope = null;
        targetSlot = null;
        bookSlots.clear();
        recalculate();
    }

    /** Recognizes a step by its two inputs. A new name or some wear on the tool does not make it another step. */
    public void recordAnvilStep(ItemStack left, ItemStack right) {
        var operations = view().operations();
        for (var operation : operations) {
            if (completedSteps.contains(operation.number()) || !sameInput(operation.leftStack(), left) || !sameInput(operation.rightStack(), right)) continue;
            if (operation.number() == operations.getLast().number()) clear();
            else completedSteps.add(operation.number());
            return;
        }
    }
    private static boolean sameInput(ItemStack planned, ItemStack used) {
        return ItemStack.isSameItem(planned, used)
                && planned.getOrDefault(DataComponents.REPAIR_COST, 0).equals(used.getOrDefault(DataComponents.REPAIR_COST, 0))
                && EnchantmentHelper.getEnchantmentsForCrafting(planned).equals(EnchantmentHelper.getEnchantmentsForCrafting(used));
    }

    PlanHud.View view() {
        int current = 0;
        for (var operation : result.plan().map(AnvilOptimizer.Plan::operations).orElse(List.of())) {
            if (!completedSteps.contains(operation.number())) { current = operation.number(); break; }
        }
        return new PlanHud.View(displayedTarget, displayedBooks.size(), result, Set.copyOf(completedSteps), current,
                System.nanoTime() - noticeEnd < 0 ? notice : "", EfficientEnchantingClient.MARK_ITEM_KEY.getTranslatedKeyMessage().getString());
    }

    /** Where the panels go beside a container: its wider free side, scaled down where even that is too narrow. */
    record Placement(int x, int width, float scale) {
        static Placement beside(int screenWidth, int containerLeft, int containerWidth) {
            int right = screenWidth - containerLeft - containerWidth - 2 * EeUi.MARGIN, left = containerLeft - 2 * EeUi.MARGIN;
            boolean onRight = right >= PlanHud.MIN_WIDTH || right >= left;
            int space = onRight ? right : left;
            if (space <= 0) return null;
            int width = Math.clamp(space, PlanHud.MIN_WIDTH, EeUi.PANEL);
            float scale = Math.min(1, space / (float) width);
            return new Placement(onRight ? containerLeft + containerWidth + EeUi.MARGIN : containerLeft - EeUi.MARGIN - Math.round(width * scale), width, scale);
        }
    }

    public void renderPanel(GuiGraphicsExtractor g, Font font, int screenWidth, int screenHeight, int containerLeft, int containerWidth, int mx, int my) {
        var place = active() ? Placement.beside(screenWidth, containerLeft, containerWidth) : null;
        if (place == null) return;
        g.nextStratum();
        int height = screenHeight - 2 * EeUi.MARGIN;
        if (place.scale() == 1) {
            PlanHud.render(g, font, view(), place.x(), EeUi.MARGIN, place.width(), height, EeUi.SCREEN, 1, mx, my);
            return;
        }
        g.pose().pushMatrix();
        g.pose().translate(place.x(), EeUi.MARGIN);
        g.pose().scale(place.scale(), place.scale());
        PlanHud.render(g, font, view(), 0, 0, place.width(), (int) (height / place.scale()), EeUi.SCREEN, 1, -1, -1);
        g.pose().popMatrix();
    }

    /** Right column of the world HUD, ending above the hotbar. */
    public void renderHud(GuiGraphicsExtractor g, Font font, int screenWidth, int screenHeight, float opacity) {
        int width = Math.min(EeUi.PANEL, (screenWidth - 20) / 2);
        PlanHud.render(g, font, view(), screenWidth - EeUi.MARGIN - width, EeUi.MARGIN, width, screenHeight - 48 - EeUi.MARGIN, EeUi.HUD, opacity, -1, -1);
    }

    public void renderSelections(AbstractContainerMenu scope, GuiGraphicsExtractor g, Font font) {
        if (!active()) return;
        markers(scope).forEach((slot, label) -> marker(g, font, slot, label));
    }

    /** The slots of this menu that hold a marked or planned item, with their labels. */
    Map<Slot, String> markers(AbstractContainerMenu scope) {
        Map<Slot, String> markers = new IdentityHashMap<>();
        boolean own = ownerScope == scope;
        mark(markers, scope, displayedTarget, own ? targetSlot : null, "T");
        List<Slot> books = own ? List.copyOf(bookSlots) : List.of();
        for (int i = 0; i < displayedBooks.size(); i++)
            mark(markers, scope, displayedBooks.get(i), i < books.size() ? books.get(i) : null, "B" + (i + 1));
        for (var operation : view().operations()) mark(markers, scope, operation.resultStack(), null, operation.output());
        return markers;
    }
    private static void mark(Map<Slot, String> markers, AbstractContainerMenu menu, ItemStack marked, Slot preferred, String label) {
        if (marked.isEmpty()) return;
        if (preferred != null && !markers.containsKey(preferred) && ItemStack.matches(preferred.getItem(), marked)) {
            markers.put(preferred, label);
            return;
        }
        for (Slot slot : menu.slots) {
            if (!markers.containsKey(slot) && slot.isActive() && ItemStack.matches(slot.getItem(), marked)) {
                markers.put(slot, label);
                return;
            }
        }
    }
    private static void marker(GuiGraphicsExtractor g, Font font, Slot slot, String label) {
        int color = labelColor(label);
        g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, color & 0xFFFFFF | 0x20000000);
        g.outline(slot.x - 1, slot.y - 1, 18, 18, color);
        g.fill(slot.x, slot.y, slot.x + font.width(label) + 2, slot.y + 10, EeUi.alpha(EeUi.BACKGROUND, EeUi.SCREEN));
        g.text(font, label, slot.x + 1, slot.y + 1, color, true);
    }

    /** "T" is the target, "B3" a marked book and "#2" the book made in step 2. */
    static int labelColor(String label) {
        if (label.startsWith("#")) return COMBINED_BOOK_COLOR;
        if (label.startsWith("B")) return BOOK_COLORS[(Integer.parseInt(label.substring(1)) - 1) % BOOK_COLORS.length];
        return EeUi.ACCENT;
    }
}
