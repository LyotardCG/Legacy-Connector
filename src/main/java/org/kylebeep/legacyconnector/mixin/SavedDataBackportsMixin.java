package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stacks of the copies in what a mod or the game keeps for the whole world (compat/backport). */
@Mixin(DimensionDataStorage.class)
public abstract class SavedDataBackportsMixin {
    @Shadow
    @Final
    private HolderLookup.Provider registries;

    @Inject(method = "readTagFromDisk", at = @At("RETURN"))
    private void legacyconnector$backports(String name, DataFixTypes fix, int version, CallbackInfoReturnable<CompoundTag> cir) {
        org.kylebeep.legacyconnector.compat.backport.BackportItems.savedData(cir.getReturnValue(), registries);
    }
}
