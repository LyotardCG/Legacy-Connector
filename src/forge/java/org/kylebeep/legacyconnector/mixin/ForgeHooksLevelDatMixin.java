package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.WorldData;
import net.minecraftforge.common.ForgeHooks;
import org.kylebeep.legacyconnector.core.MissingContent;
import org.kylebeep.legacyconnector.core.WorldNotes;
import org.kylebeep.legacyconnector.core.WorldQuestion;
import org.kylebeep.legacyconnector.core.numbers.SavedNumbers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reads and writes what the layer keeps in {@code level.dat}. Forge 1.20.1 does its own mods' registry snapshot itself. */
@Mixin(value = ForgeHooks.class, remap = false)
public abstract class ForgeHooksLevelDatMixin {
    @Inject(method = "readAdditionalLevelSaveData", at = @At("HEAD"))
    private static void legacyconnector$read(CompoundTag rootTag, LevelStorageSource.LevelDirectory levelDirectory, CallbackInfo ci) {
        WorldQuestion.begin();
        MissingContent.onLevelRead(rootTag);
        WorldNotes.onLevelRead(rootTag, levelDirectory.path());
        SavedNumbers.onLevelRead(rootTag, levelDirectory.dataFile());
    }

    @Inject(method = "writeAdditionalLevelSaveData", at = @At("TAIL"))
    private static void legacyconnector$write(WorldData worldData, CompoundTag levelTag, CallbackInfo ci) {
        MissingContent.onLevelWrite(levelTag);
    }
}
