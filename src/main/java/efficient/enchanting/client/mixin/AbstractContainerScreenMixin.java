package efficient.enchanting.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import efficient.enchanting.client.EfficientEnchantingClient;
import efficient.enchanting.client.render.ContainerScreenHost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements ContainerScreenHost {
    @Shadow protected int leftPos;
    @Shadow @Final protected int imageWidth;
    @Shadow protected abstract boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY);

    @Unique private boolean efficientEnchanting$suppressRelease;

    @Unique private AbstractContainerScreen<?> efficientEnchanting$screen() { return (AbstractContainerScreen<?>) (Object) this; }

    /** Vanilla's own lookup returns a slot up to 26.3 and a widget since 26.4; the test behind it stayed the same. */
    @Unique private Slot efficientEnchanting$slotAt(double x, double y) {
        for (Slot slot : efficientEnchanting$screen().getMenu().slots) {
            if (slot.isActive() && isHovering(slot.x, slot.y, 16, 16, x, y)) return slot;
        }
        return null;
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void efficientEnchanting$select(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || !EfficientEnchantingClient.isMarkItemKeyDown(event)) return;
        Slot slot = efficientEnchanting$slotAt(event.x(), event.y());
        if (slot != null) EfficientEnchantingClient.SELECTION_CONTROLLER.toggle(efficientEnchanting$screen().getMenu(), slot);
        efficientEnchanting$suppressRelease = true;
        cir.setReturnValue(true);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void efficientEnchanting$release(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (efficientEnchanting$suppressRelease && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            efficientEnchanting$suppressRelease = false;
            cir.setReturnValue(true);
        }
    }

    @Override public void efficientEnchanting$extractMarkers(GuiGraphicsExtractor g) {
        EfficientEnchantingClient.SELECTION_CONTROLLER.renderSelections(efficientEnchanting$screen().getMenu(), g, Minecraft.getInstance().font);
    }
    @Override public void efficientEnchanting$extractPlan(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        var screen = efficientEnchanting$screen();
        EfficientEnchantingClient.SELECTION_CONTROLLER.renderPanel(g, Minecraft.getInstance().font, screen.width, screen.height,
                leftPos, imageWidth, mouseX, mouseY);
    }
}
