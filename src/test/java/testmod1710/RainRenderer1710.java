package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.EntityRenderer;

/** A mod's game renderer with rain of its own. */
public class RainRenderer1710 extends EntityRenderer {
    public int drawn;

    @Override
    public void renderRainSnow(float partialTicks) {
        drawn++;
    }

    /** One that extends it and leaves the rain alone. */
    public static class Heir extends RainRenderer1710 {
    }

    /** One that changes something else. */
    public static class Other extends EntityRenderer {
    }
}
