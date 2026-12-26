package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** The two methods 1.16's {@code MapItemSavedData} filled an instance with, put back empty for the hooks of legacy mods ({@code E} rows). */
public interface LegacyMapPoints {
    /** 1.16 {@code load(tag)}: called once the static 1.21.1 {@code load} has filled the map. */
    void lc$load(CompoundTag tag);

    /** 1.16 {@code lockData(original)}: called on the copy {@code locked()} answers. */
    void lc$lockData(MapItemSavedData original);
}
