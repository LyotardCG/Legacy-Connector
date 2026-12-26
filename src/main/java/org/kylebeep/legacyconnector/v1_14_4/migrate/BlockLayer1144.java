package org.kylebeep.legacyconnector.v1_14_4.migrate;

/**
 * Minecraft 1.14's {@code BlockRenderLayer} (Mojang name {@code net.minecraft.world.level.BlockLayer}), which 1.15 replaced with {@code RenderType}. A 1.14.4 jar's
 * references to it are renamed to this enum (forward/1.14.4/mc-classes.tsv); the layer a block or fluid answers from {@code getRenderLayer()} becomes its
 * chunk render type at client setup ({@link LayersClient1144}). Same constants, same order and the same {@code toString} as 1.14.
 */
public enum BlockLayer1144 {
    SOLID("Solid"),
    CUTOUT_MIPPED("Mipped Cutout"),
    CUTOUT("Cutout"),
    TRANSLUCENT("Translucent");

    private final String name;

    BlockLayer1144(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
