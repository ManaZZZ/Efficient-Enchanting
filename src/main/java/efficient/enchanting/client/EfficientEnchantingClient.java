package efficient.enchanting.client;

import com.mojang.blaze3d.platform.InputConstants;
import efficient.enchanting.client.compat.ClientCompat;
import efficient.enchanting.client.planner.PlanHudElement;
import efficient.enchanting.client.planner.SelectionController;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EfficientEnchantingClient implements ClientModInitializer {
    public static final String MOD_ID = "efficient-enchanting";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final SelectionController SELECTION_CONTROLLER = new SelectionController();
    public static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "controls"));
    public static final KeyMapping MARK_ITEM_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.efficient-enchanting.mark_item", ClientCompat.keyboardType(), InputConstants.KEY_LCONTROL, KEY_CATEGORY));

    @Override public void onInitializeClient() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "persistent_plan"), new PlanHudElement());
        // Marked stacks refer to the enchantments of the world they came from. A task queued in a disconnect event
        // would not do: Minecraft drops its queue when it disconnects.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null && SELECTION_CONTROLLER.active()) SELECTION_CONTROLLER.clear();
        });
        LOGGER.info("Efficient Enchanting initialized for Minecraft {}", ClientCompat.family());
    }

    public static boolean isMarkItemKeyDown(MouseButtonEvent click) {
        InputConstants.Key key = KeyMappingHelper.getBoundKeyOf(MARK_ITEM_KEY);
        if (key.equals(InputConstants.UNKNOWN)) return false;
        var client = Minecraft.getInstance();
        if (key.getType() == InputConstants.Type.MOUSE)
            return key.getValue() == click.button() || ClientCompat.mouseDown(client, key.getValue());
        if (key.getType() == ClientCompat.keyboardType()) return ClientCompat.keyDown(client, key.getValue());
        return MARK_ITEM_KEY.isDown();
    }
}
