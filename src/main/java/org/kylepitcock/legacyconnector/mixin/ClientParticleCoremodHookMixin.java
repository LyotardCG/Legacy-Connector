package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.particles.ParticleOptions;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coremod hook sites (generic, {@code CoremodSites.BLOCK_PARTICLE}, {@code POTION_PARTICLE_SCALE}): 1.7.10 coremods hook RenderGlobal.doSpawnParticle, where
 * every particle spawned by name was made; 1.21 makes the particles spawned through the level in {@code LevelRenderer.addParticleInternal}. A hook can drop
 * the block particles of a block (sprint and fall particles) and size the potion effect particles. No-ops without such hooks.
 */
@CoremodHook
@Mixin(LevelRenderer.class)
public abstract class ClientParticleCoremodHookMixin {
    @Inject(method = "addParticleInternal(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"),
            cancellable = true, require = 0)
    private void legacyconnector$coremodBlockParticle(ParticleOptions options, boolean force, boolean decreased, double x, double y, double z, double dx,
            double dy, double dz, CallbackInfoReturnable<Particle> cir) {
        if (CoremodSites.BLOCK_PARTICLE.listed() && CoremodSites.blockParticleDropped(options)) cir.setReturnValue(null);
    }

    @Inject(method = "addParticleInternal(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("RETURN"),
            require = 0)
    private void legacyconnector$coremodPotionParticleScale(ParticleOptions options, boolean force, boolean decreased, double x, double y, double z, double dx,
            double dy, double dz, CallbackInfoReturnable<Particle> cir) {
        if (CoremodSites.POTION_PARTICLE_SCALE.listed()) CoremodSites.Client.particleMade(options, cir.getReturnValue());
    }
}
