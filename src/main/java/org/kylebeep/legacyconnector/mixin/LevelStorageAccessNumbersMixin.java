package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.kylebeep.legacyconnector.core.numbers.SavedNumbers;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Old blocks' and items' numbers go into every {@code level.dat} the game writes, also of a world it did not open. */
@Mixin(LevelStorageSource.LevelStorageAccess.class)
public abstract class LevelStorageAccessNumbersMixin {
    @Shadow
    @Final
    LevelStorageSource.LevelDirectory levelDirectory;

    @ModifyArg(method = "saveDataTag(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/storage/WorldData;Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtIo;writeCompressed(Lnet/minecraft/nbt/CompoundTag;Ljava/io/File;)V"))
    private CompoundTag legacyconnector$numbers(CompoundTag tag) {
        SavedNumbers.onLevelWrite(tag, levelDirectory.dataFile());
        org.kylebeep.legacyconnector.core.WorldNotes.onLevelWrite(tag, levelDirectory.path(),
                net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer() != null);
        return tag;
    }
}
