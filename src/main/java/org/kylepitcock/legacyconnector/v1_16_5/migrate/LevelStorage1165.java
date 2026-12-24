package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.mojang.serialization.DataResult;
import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.ChunkStorage;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.storage.WorldData;

/**
 * Forge 36 (1.16.5) members of the level storage that 1.17-1.21 reshaped (stage A1 rows in {@code forward/1.16.5/mc-calls.tsv}, "level storage (round 10,
 * fork B)"): files became paths, chunk reads became futures, the dragon fight became a record, the data pack list moved into the data configuration and
 * the spawn point is set as a whole.
 */
public final class LevelStorage1165 {
    private LevelStorage1165() {}

    /** {@code ChunkStorage.read(pos)} / {@code ChunkMap.read(pos)}: the chunk's tag, read now; null when there is none (as 1.16). */
    public static CompoundTag read(ChunkStorage storage, ChunkPos pos) {
        Optional<CompoundTag> tag = storage.read(pos).join();
        return tag.orElse(null);
    }

    /** {@code LevelStorageSource.getLevelList()}: the summaries of the saved worlds. */
    public static List<LevelSummary> getLevelList(LevelStorageSource source) throws LevelStorageException {
        return source.loadLevelSummaries(source.findLevelCandidates()).join();
    }

    /** {@code LevelStorageAccess.getDimensionPath(level)}: the folder as a file. */
    public static File getDimensionPath(LevelStorageSource.LevelStorageAccess access, ResourceKey<Level> level) {
        return access.getDimensionPath(level).toFile();
    }

    /** {@code LevelSummary.getIcon()}: the icon as a file. */
    public static File getIcon(LevelSummary summary) {
        Path icon = summary.getIcon();
        return icon == null ? null : icon.toFile();
    }

    /** {@code WorldData.endDragonFightData()}: the dragon fight in 1.16's tag form (the record's own codec writes the same keys). */
    public static CompoundTag endDragonFightData(WorldData data) {
        DataResult<net.minecraft.nbt.Tag> tag = EndDragonFight.Data.CODEC.encodeStart(NbtOps.INSTANCE, data.endDragonFightData());
        return tag.result().filter(CompoundTag.class::isInstance).map(CompoundTag.class::cast).orElseGet(CompoundTag::new);
    }

    /** {@code WorldData.getDataPackConfig()}: the enabled and disabled data packs. */
    public static DataPackConfig getDataPackConfig(WorldData data) {
        return data.getDataConfiguration().dataPacks();
    }

    /** {@code PrimaryLevelData.setXSpawn / setYSpawn / setZSpawn}: one coordinate of the spawn point, the rest and the angle kept. */
    public static void setXSpawn(PrimaryLevelData data, int x) {
        BlockPos p = data.getSpawnPos();
        data.setSpawn(new BlockPos(x, p.getY(), p.getZ()), data.getSpawnAngle());
    }

    public static void setYSpawn(PrimaryLevelData data, int y) {
        BlockPos p = data.getSpawnPos();
        data.setSpawn(new BlockPos(p.getX(), y, p.getZ()), data.getSpawnAngle());
    }

    public static void setZSpawn(PrimaryLevelData data, int z) {
        BlockPos p = data.getSpawnPos();
        data.setSpawn(new BlockPos(p.getX(), p.getY(), z), data.getSpawnAngle());
    }
}
