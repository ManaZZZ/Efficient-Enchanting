package efficient.enchanting.client.mixin;

import efficient.enchanting.client.render.ContainerScreenHost;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 26.1–26.3 container hook: slots are drawn relative to the container, and render methods receive the mouse. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerRenderHookMixin {
    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void efficientEnchanting$markers(GuiGraphicsExtractor g, int mx, int my, CallbackInfo ci) {
        ((ContainerScreenHost) this).efficientEnchanting$extractMarkers(g);
    }
    @Inject(method = "extractContents", at = @At("TAIL"))
    private void efficientEnchanting$panel(GuiGraphicsExtractor g, int mx, int my, float delta, CallbackInfo ci) {
        ((ContainerScreenHost) this).efficientEnchanting$extractPlan(g, mx, my);
    }
}
