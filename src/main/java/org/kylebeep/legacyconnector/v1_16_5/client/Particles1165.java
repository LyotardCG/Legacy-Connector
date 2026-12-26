package org.kylebeep.legacyconnector.v1_16_5.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SimpleAnimatedParticle;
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

    /**
     * The gravity of a {@code BaseAshSmokeParticle} or {@code SimpleAnimatedParticle}. Up to 1.16.5 their tick added it to the vertical speed as it is;
     * since 1.17 the tick of {@code Particle} takes 0.04 times the gravity off. Mojang converted its own particles alike: smoke 0.004 to -0.1, the end rod's
     * -5.0E-4 to 0.0125, the totem's -0.05 to 1.25.
     * Only the constructor's argument passes here: a subclass that writes the inherited {@code gravity} field afterwards means the old unit and is not converted.
     */
    public static float gravity(double added) {
        return (float) (added / -0.04D);
    }

    public static float gravity(float added) {
        return (float) (added / -0.04D);
    }

    /** {@code SimpleAnimatedParticle.setBaseAirFriction}: what the speed is multiplied by each tick, {@code Particle.friction} since 1.17 (0.91 unless set, in both). */
    public static void setBaseAirFriction(SimpleAnimatedParticle particle, float friction) {
        particle.friction = friction;
    }
}
