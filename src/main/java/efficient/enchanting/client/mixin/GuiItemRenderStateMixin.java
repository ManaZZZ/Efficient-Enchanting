package efficient.enchanting.client.mixin;

import efficient.enchanting.client.render.HudItemOpacity;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiItemRenderState.class)
public abstract class GuiItemRenderStateMixin implements HudItemOpacity {
    @Unique private float efficientEnchanting$opacity = 1;
    @Override public float efficientEnchanting$getOpacity() { return efficientEnchanting$opacity; }
    @Override public void efficientEnchanting$setOpacity(float opacity) { efficientEnchanting$opacity = Math.clamp(opacity, 0, 1); }
}
