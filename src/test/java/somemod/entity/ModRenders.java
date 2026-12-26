package somemod.entity;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.culling.ICamera;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.Render;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** A renderer outside the layer's own packages with a {@code shouldRender} of its own, as a mod's boss has. */
public final class ModRenders {
    private ModRenders() {}

    public static class Always extends Render<Entity> {
        public Always() {
            super(null);
        }

        @Override
        public boolean shouldRender(Entity entity, ICamera camera, double x, double y, double z) {
            return true;
        }

        @Override
        public ResourceLocation getEntityTexture(Entity entity) {
            return null;
        }
    }
}
