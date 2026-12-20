package efficient.enchanting.client.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** What the version-specific render hooks call on a container screen. */
public interface ContainerScreenHost {
    /** Coordinates are relative to the container, like those of its slots. */
    void efficientEnchanting$extractMarkers(GuiGraphicsExtractor g);
    void efficientEnchanting$extractPlan(GuiGraphicsExtractor g, int mouseX, int mouseY);
}
