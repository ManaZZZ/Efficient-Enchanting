package efficient.enchanting.client.planner;

import efficient.enchanting.client.EfficientEnchantingClient;
import efficient.enchanting.client.compat.ClientCompat;
import efficient.enchanting.client.render.HudElementBase;
import efficient.enchanting.client.render.HudFade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The plan in the world. F1 and open screens hide it at once; containers draw their own copy beside the slots. */
public final class PlanHudElement extends HudElementBase {
    private final HudFade fade = new HudFade();
    private long lastFrame;

    @Override protected void extractHud(GuiGraphicsExtractor g) {
        var mc = Minecraft.getInstance();
        var plan = EfficientEnchantingClient.SELECTION_CONTROLLER;
        if (mc.player == null || ClientCompat.hudHidden(mc) || ClientCompat.screen(mc) != null || !plan.active()) {
            fade.reset();
            lastFrame = 0;
            return;
        }
        long now = System.nanoTime();
        float opacity = fade.advance(true, lastFrame == 0 ? 0 : (now - lastFrame) / 1.0e9);
        lastFrame = now;
        // The font draws nearly transparent text opaque.
        if (opacity >= 4f / 255) plan.renderHud(g, mc.font, g.guiWidth(), g.guiHeight(), opacity);
    }
}
