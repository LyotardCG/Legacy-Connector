package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.level.storage.LevelStorageSource;

/**
 * 1.20.1's {@code LevelStorageSource.readLevelData(levelDirectory, reader)} read a world's level.dat (the world's data and its data packs); 1.21.1 reads
 * it in {@code LevelStorageAccess.getDataTag}. The layer puts the method back ({@code E} row, {@code LegacyLevelStorageMethodsMixin}) and asks it there,
 * so 1.20.1 injections into its head (a mod that fixes old data in level.dat before the world loads) run before the read.
 */
public interface LegacyLevelData1201 {
    void lc$readLevelData(LevelStorageSource.LevelDirectory directory);
}
