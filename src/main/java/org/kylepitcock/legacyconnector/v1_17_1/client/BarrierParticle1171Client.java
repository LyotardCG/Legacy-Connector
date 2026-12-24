package org.kylepitcock.legacyconnector.v1_17_1.client;

import net.minecraft.client.particle.BlockMarker;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.kylepitcock.legacyconnector.v1_17_1.world.BarrierParticle1171;

/** The client side of {@link BarrierParticle1171}: the layer's barrier type draws the block marker 1.18+ draws for a barrier block. */
public final class BarrierParticle1171Client {
    private BarrierParticle1171Client() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterParticleProvidersEvent e) -> {
            BlockMarker.Provider marker = new BlockMarker.Provider();
            e.registerSpecial(BarrierParticle1171.TYPE, (type, level, x, y, z, dx, dy, dz) ->
                    marker.createParticle(new BlockParticleOption(ParticleTypes.BLOCK_MARKER, Blocks.BARRIER.defaultBlockState()), level, x, y, z, dx, dy, dz));
        });
    }
}
