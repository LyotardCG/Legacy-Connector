package org.kylepitcock.legacyconnector.v1_17_1.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.neoforged.bus.api.BusBuilder;
import org.junit.jupiter.api.Test;

/** 1.16's {@code ParticleTypes.BARRIER}: the layer's own simple type once registered (the same instance a static read got before). */
class BarrierParticle1171Test {
    @Test
    void barrierIsTheLayersTypeOnceRegistered() {
        BarrierParticle1171.register(BusBuilder.builder().build());
        assertSame(BarrierParticle1171.TYPE, Features1171.barrierParticle());
        assertSame(BarrierParticle1171.TYPE, BarrierParticle1171.barrier(), "every read answers the same instance");
        assertFalse(BarrierParticle1171.TYPE.getOverrideLimiter(), "1.16 registered the barrier without overriding the particle limit");
        assertEquals("legacyconnector:barrier", BarrierParticle1171.ID.toString());
        // named before the registry event: a mod's construction reads particle names (Integrated Dynamics' particle aspects)
        assertEquals(BarrierParticle1171.ID, org.kylepitcock.legacyconnector.v1_18_2.migrate.RegistryNames1182.getRegistryName(BarrierParticle1171.TYPE));
    }
}
