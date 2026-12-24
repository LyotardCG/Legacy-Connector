package org.kylepitcock.legacyconnector.v1_16_5.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;

/** Particle API of Minecraft 1.16.5 that 1.17 changed ({@code forward/1.16.5/mc-calls.tsv}, stage A1). */
public final class Particles1165 {
    private Particles1165() {}

    /**
     * {@code =args} token of {@code super(level, x, y, z)} in a 1.16 {@code SuspendedParticle} subclass: 1.17's constructor picks a sprite of a set it is
     * given; 1.16's took none (the provider picked one afterwards, as the mod's provider still does). This set answers the particle atlas's missing sprite
     * until then.
     */
    public static SpriteSet noSprites() {
        return NO_SPRITES;
    }

    private static final SpriteSet NO_SPRITES = new SpriteSet() {
        @Override
        public TextureAtlasSprite get(int age, int lifetime) {
            return missing();
        }

        @Override
        public TextureAtlasSprite get(RandomSource random) {
            return missing();
        }
    };

    static TextureAtlasSprite missing() {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_PARTICLES).apply(MissingTextureAtlasSprite.getLocation());
    }

    /**
     * {@code terrainParticle.init()}: 1.16 took the block position from the particle's and tinted it by the block's colour there (not grass); 1.17's
     * constructor does both, so the particle is ready.
     */
    public static TerrainParticle init(TerrainParticle particle) {
        return particle;
    }
}
