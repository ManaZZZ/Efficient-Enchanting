package efficient.enchanting.client.render;

/** Opacity belongs to an individual GUI draw, never to the shared item model or atlas. */
public interface HudItemOpacity {
    float efficientEnchanting$getOpacity();
    void efficientEnchanting$setOpacity(float opacity);
}
