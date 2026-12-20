package efficient.enchanting.client.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.sdl.SDLMouse;

/** Minecraft 26.3 client API adapter; shared features call this boundary. */
public final class ClientCompat {
    private ClientCompat() {}
    public static String family() { return "26.3"; }
    public static Screen screen(Minecraft client) { return client.gui.screen(); }
    public static boolean hudHidden(Minecraft client) { return client.gui.hud.isHidden(); }
    public static InputConstants.Type keyboardType() { return InputConstants.Type.KEYBOARD; }
    /** Key mappings do not count as held while a screen is open, so this asks the window itself. */
    public static boolean keyDown(Minecraft client, int key) { return InputConstants.isKeyDown(key); }
    public static boolean mouseDown(Minecraft client, int button) { return (SDLMouse.SDL_GetMouseState(null, null) & 1 << button - 1) != 0; }
}
