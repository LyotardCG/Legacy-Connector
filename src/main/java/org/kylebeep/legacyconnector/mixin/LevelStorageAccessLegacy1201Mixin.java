package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.storage.LevelStorageSource;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyLevelData1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Before 1.21.1 reads a world's level.dat ({@code getDataTag}, where 1.20.1 called {@code readLevelData}): the put-back {@code readLevelData}
 * ({@link LegacyLevelData1201}) runs, so 1.20.1 injections into its head (fixing old data in the file first) act at the same point. Without one it does
 * nothing.
 */
@Mixin(LevelStorageSource.LevelStorageAccess.class)
public abstract class LevelStorageAccessLegacy1201Mixin {
    @Shadow
    @Final
    LevelStorageSource.LevelDirectory levelDirectory;

    @Shadow
    public abstract LevelStorageSource parent();

    @Inject(method = "getDataTag(Z)Lcom/mojang/serialization/Dynamic;", at = @At("HEAD"))
    private void legacyconnector$readLevelData(boolean fallback, CallbackInfoReturnable<?> cir) {
        if ((Object) parent() instanceof LegacyLevelData1201 data) data.lc$readLevelData(levelDirectory);
    }
}
