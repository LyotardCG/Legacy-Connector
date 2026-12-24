package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.DripParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * {@code DripParticle.WaterFallProvider} of Minecraft 1.16 to 1.19.2 (mc-classes.tsv renames it to this class for those jars): the falling water drip
 * provider, which mods registered for their own drip particles ({@code WaterFallProvider::new}). 1.19.3 turned the drip providers into static factory
 * methods; this provider makes the particle with {@link DripParticle#createWaterFallParticle} and gives it a sprite of its set, as the game's
 * registration of that factory does.
 */
public class WaterFallProvider1192 implements ParticleProvider<SimpleParticleType> {
    protected final SpriteSet sprite;

    public WaterFallProvider1192(SpriteSet sprite) {
        this.sprite = sprite;
    }

    @Override
    public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
            double zSpeed) {
        TextureSheetParticle particle = DripParticle.createWaterFallParticle(type, level, x, y, z, xSpeed, ySpeed, zSpeed);
        if (particle != null) particle.pickSprite(this.sprite);
        return particle;
    }
}
