package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyMapPoints;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.16 loaded and locked a map on the instance ({@code load(tag)}, {@code lockData(original)}); 1.21.1 answers a new one from {@code load} and
 * {@code locked}. Legacy hooks that keep data of their own beside the map's land in the methods put back here. Applied before mods' mixins (priority).
 */
@Mixin(value = MapItemSavedData.class, priority = 100)
public abstract class MapItemSavedDataLegacyPointsMixin implements LegacyMapPoints {
    @Override
    public void lc$load(CompoundTag tag) {
    }

    @Override
    public void lc$lockData(MapItemSavedData original) {
    }

    @Inject(method = "load", at = @At("RETURN"), require = 0)
    private static void legacyconnector$loaded(CompoundTag tag, HolderLookup.Provider registries, CallbackInfoReturnable<MapItemSavedData> cir) {
        if (cir.getReturnValue() instanceof LegacyMapPoints map) map.lc$load(tag);
    }

    @Inject(method = "locked", at = @At("RETURN"), require = 0)
    private void legacyconnector$locked(CallbackInfoReturnable<MapItemSavedData> cir) {
        if (cir.getReturnValue() instanceof LegacyMapPoints map) map.lc$lockData((MapItemSavedData) (Object) this);
    }
}
