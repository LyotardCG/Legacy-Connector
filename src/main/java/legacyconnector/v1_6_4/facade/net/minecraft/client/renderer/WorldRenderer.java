package legacyconnector.v1_6_4.facade.net.minecraft.client.renderer;

/** Facade of the 1.7.10 shim's {@code WorldRenderer} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class WorldRenderer {
    private WorldRenderer() {}

    /** {@code updateRenderer()}: rebuilds the section when it needs one (1.7.10 also takes the viewer, for the order of translucent faces). */
    public static void updateRenderer(legacyconnector.v1_7_10.net.minecraft.client.renderer.WorldRenderer self) {
        if (!self.needsUpdate) return;
        self.updateRenderer(legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$renderViewEntity(legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft()));
    }
}
