package efficient.enchanting.client.mixin;

import efficient.enchanting.client.EfficientEnchantingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    /** Before the inputs are used up. The taken stack is no help: after a shift-click it is already empty. */
    @Inject(method = "onTake", at = @At("HEAD"))
    private void efficientEnchanting$recordStep(Player player, ItemStack carried, CallbackInfo ci) {
        if (player != Minecraft.getInstance().player) return;
        var menu = (AnvilMenu) (Object) this;
        EfficientEnchantingClient.SELECTION_CONTROLLER.recordAnvilStep(menu.getSlot(AnvilMenu.INPUT_SLOT).getItem(),
                menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem());
    }
}
