package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_16_5.migrate.CachedState1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The state of a 1.13 to 1.16 mod's block entity changed: its {@code clearCache()} is called, as those versions did ({@link CachedState1165}). */
@Mixin(BlockEntity.class)
public abstract class BlockEntityCache1165Mixin {
    @Inject(method = "setBlockState", at = @At("RETURN"), require = 0)
    private void legacyconnector$clearCache(BlockState state, CallbackInfo ci) {
        if (this instanceof CachedState1165 own) own.clearCache();
    }
}
