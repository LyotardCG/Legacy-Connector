package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.world.level.Level;

/** The game's particle factories asked with any level, as until 1.15 (forward/1.15.2/mc-calls.tsv). */
public final class Particles1152 {
    private Particles1152() {}

    /** Null for a level that is not the client's, as for a particle the factory does not make. */
    public static Particle terrain(TerrainParticle.Provider provider, BlockParticleOption option, Level level, double x, double y, double z, double dx, double dy, double dz) {
        return level instanceof ClientLevel client ? provider.createParticle(option, client, x, y, z, dx, dy, dz) : null;
    }
}
