package efficient.enchanting.client.mixin;

import efficient.enchanting.client.render.ContainerScreenHost;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 26.4 container hook: slots are widgets in screen coordinates, and the extractor knows the mouse. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerRenderHookMixin {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;

    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void efficientEnchanting$markers(GuiGraphicsExtractor g, CallbackInfo ci) {
        g.pose().pushMatrix();
        g.pose().translate(leftPos, topPos);
        ((ContainerScreenHost) this).efficientEnchanting$extractMarkers(g);
        g.pose().popMatrix();
    }
    @Inject(method = "extractContents", at = @At("TAIL"))
    private void efficientEnchanting$panel(GuiGraphicsExtractor g, CallbackInfo ci) {
        ((ContainerScreenHost) this).efficientEnchanting$extractPlan(g, g.mouseX(), g.mouseY());
    }
}
