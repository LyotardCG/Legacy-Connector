package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.particle.FallingDustParticle;
import net.minecraft.core.particles.BlockParticleOption;
import org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The dust under a hanging 1.12.2 falling block has the colour the block names ({@code BlockFalling.getDustColor}, black unless a mod says otherwise), as
 * the modern particle takes it from its own {@code FallingBlock}.
 */
@Mixin(FallingDustParticle.Provider.class)
public abstract class FallingDustColor1122Mixin {
    @ModifyExpressionValue(method = "createParticle(Lnet/minecraft/core/particles/BlockParticleOption;Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/color/block/BlockColors;getColor(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I"), require = 0)
    private int legacyconnector$dustColor(int color, @Local(argsOnly = true) BlockParticleOption option) {
        if (!(option.getState().getBlock() instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block)) return color;
        try {
            var state = StatesBridge1122.toLegacy(option.getState());
            return state != null && state.getBlock() instanceof legacyconnector.v1_12_2.net.minecraft.block.BlockFalling falling ? falling.getDustColor(state) : color;
        } catch (RuntimeException | LinkageError e) {
            return color;
        }
    }
}
