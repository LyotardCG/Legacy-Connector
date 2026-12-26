package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.v1_12_2.bridge.TileViewData1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What 1.12.2 mods attached to one of the game's block entities is saved with it (see {@link TileViewData1122}). */
@Mixin(BlockEntity.class)
public abstract class BlockEntityTileData1122Mixin {
    @Inject(method = "saveWithoutMetadata", at = @At("HEAD"))
    private void legacyconnector$saveTileData1122(HolderLookup.Provider registries, CallbackInfoReturnable<CompoundTag> cir) {
        TileViewData1122.save((BlockEntity) (Object) this);
    }
}
