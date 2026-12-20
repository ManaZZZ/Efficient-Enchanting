package efficient.enchanting.client.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Minecraft 26.2 client API adapter; shared features call this boundary. */
public final class ClientCompat {
    private ClientCompat() {}
    public static String family() { return "26.2"; }
    public static Screen screen(Minecraft client) { return client.gui.screen(); }
    public static boolean hudHidden(Minecraft client) { return client.gui.hud.isHidden(); }
    public static InputConstants.Type keyboardType() { return InputConstants.Type.KEYSYM; }
    /** Key mappings do not count as held while a screen is open, so this asks the window itself. */
    public static boolean keyDown(Minecraft client, int key) { return InputConstants.isKeyDown(client.getWindow(), key); }
    public static boolean mouseDown(Minecraft client, int button) { return GLFW.glfwGetMouseButton(client.getWindow().handle(), button) == GLFW.GLFW_PRESS; }
}
