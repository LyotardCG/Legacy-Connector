package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.BlockEntity1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge 1.16 block entities joined their level in {@code setLevelAndPosition(level, pos)}, which the world called; 1.21.1 calls {@code setLevel(level)}.
 * A block entity whose class overrides the old method gets that override instead ({@link BlockEntity1165#legacySetLevel}); its own super call sets the
 * level here, as for every other block entity.
 */
@Mixin(BlockEntity.class)
public abstract class BlockEntityLegacySetLevelMixin {
    @Inject(method = "setLevel", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacySetLevel(Level level, CallbackInfo ci) {
        BlockEntity self = (BlockEntity) (Object) this;
        if (BlockEntity1165.legacySetLevel(self, level, self.getBlockPos())) ci.cancel();
    }
}
