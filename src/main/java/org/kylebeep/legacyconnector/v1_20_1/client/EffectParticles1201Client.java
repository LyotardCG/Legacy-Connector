package org.kylebeep.legacyconnector.v1_20_1.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.kylebeep.legacyconnector.v1_20_1.migrate.EffectParticles1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacySpellParticle;

/** The client side of {@link EffectParticles1201}: 1.20.1's two providers, with the sprites of {@code assets/legacyconnector/particles}. */
public final class EffectParticles1201Client {
    private EffectParticles1201Client() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterParticleProvidersEvent e) -> {
            e.registerSpriteSet(EffectParticles1201.entityEffect(), LegacySpellParticle.MobProvider::new);
            e.registerSpriteSet(EffectParticles1201.ambientEntityEffect(), LegacySpellParticle.AmbientMobProvider::new);
            e.registerSpriteSet(EffectParticles1201.ambientEntityEffect1165(), LegacySpellParticle.AmbientMobProvider1165::new);
        });
    }
}
