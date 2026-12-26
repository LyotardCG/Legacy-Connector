package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.kylebeep.legacyconnector.v1_12_2.bridge.GeneratorOptions1122;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** 1.12 mods read the generator settings from level.dat itself; the keys are added as the file is written. Inert without 1.12.2 mods. */
@Mixin(LevelStorageSource.LevelStorageAccess.class)
public abstract class LevelDatLegacyKeysMixin1122 {
    @Shadow @Final LevelStorageSource.LevelDirectory levelDirectory;

    // 1.20.1 has no saveLevelData(CompoundTag): hook the root tag where saveDataTag writes it
    @ModifyArg(method = "saveDataTag(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/storage/WorldData;Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtIo;writeCompressed(Lnet/minecraft/nbt/CompoundTag;Ljava/io/File;)V"), index = 0, require = 0)
    private CompoundTag legacyconnector$legacyLevelKeys(CompoundTag tag) {
        GeneratorOptions1122.onSaveLevelData(this.levelDirectory.path(), tag);
        return tag;
    }
}
