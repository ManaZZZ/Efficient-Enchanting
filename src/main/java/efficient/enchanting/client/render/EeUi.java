package efficient.enchanting.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** The dark tooltip frame, colors and layout grid shared with Villager Trading Predictor, in Minecraft GUI coordinates. */
public final class EeUi {
    public static final int TEXT = 0xFFFFFFFF, MUTED = 0xFFA0A0A0, ACCENT = 0xFF55FF55, WARNING = 0xFFFFCC66;
    public static final int EDGE = 0xFF383838, BACKGROUND = 0xFF131313;
    /** Panel width, inner padding, text row pitch, space between panels and distance to the screen edge. */
    public static final int PANEL = 212, PAD = 8, ROW = 16, GAP = 6, MARGIN = 6;
    /** The world stays visible behind the HUD; beside a container the panels are more solid. */
    public static final float HUD = 0.7f, SCREEN = 0.88f;
    private EeUi() {}

    public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, float opacity) {
        int fill = alpha(BACKGROUND, opacity);
        g.fill(x + 2, y + 1, x + w - 2, y + h - 1, fill);
        g.fill(x + 1, y + 2, x + 2, y + h - 2, fill);
        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, fill);
        int top = alpha(EDGE, opacity), bottom = alpha(0xFF242424, opacity);
        g.fill(x + 2, y, x + w - 2, y + 1, top);
        g.fill(x, y + 2, x + 1, y + h - 2, top);
        g.fill(x + 1, y + 1, x + 2, y + 2, top);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, top);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, bottom);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, bottom);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, bottom);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, bottom);
    }

    public static int alpha(int color, float alpha) {
        return (Math.clamp(Math.round((color >>> 24) * alpha), 0, 255) << 24) | (color & 0xFFFFFF);
    }
    public static String fit(Font font, String value, int width) {
        if (width <= 0) return "";
        if (font.width(value) <= width) return value;
        return font.plainSubstrByWidth(value, Math.max(0, width - font.width("…"))) + "…";
    }
    public static boolean over(int mx, int my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    public static void tooltip(GuiGraphicsExtractor g, Font font, String value, int mx, int my) {
        int width = Math.min(240, Minecraft.getInstance().getWindow().getGuiScaledWidth() - 24);
        g.setTooltipForNextFrame(font, font.split(Component.literal(value), width), mx, my);
    }
}
