package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.server.level.ChunkLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.lighting.LevelLightEngine;

/**
 * 1.16's chunk status distances, light updates and chunk save time (forward stage A1, mc-calls.tsv and mc-fields.tsv block {@code r10-other-mc}).
 * 1.20.5 moved the distances a status needs around a full chunk from {@code ChunkStatus} to {@link ChunkLevel} (the generation pyramid); 1.16's
 * HEIGHTMAPS status (between SPAWN and FULL) is gone, SPAWN is the last status before FULL now (mc-fields.tsv).
 */
public final class ChunkStatuses1165 {
    private ChunkStatuses1165() {
    }

    /** 1.16's {@code ChunkStatus.getDistance(status)}: how far around a full chunk a chunk reaches that status (0 for FULL). */
    public static int getDistance(ChunkStatus status) {
        return ChunkLevel.byStatus(status) - ChunkLevel.byStatus(ChunkStatus.FULL);
    }

    /** 1.16's {@code ChunkStatus.getStatus(distance)} (Mojang 1.18: getStatusAroundFullChunk): the status a chunk that far from a full one reaches. */
    public static ChunkStatus getStatusAroundFullChunk(int distance) {
        return ChunkLevel.getStatusAroundFullChunk(distance);
    }

    /** 1.16's {@code ChunkStatus.maxDistance()}: the distance at which a chunk is no longer loaded ({@code 33 + maxDistance()} was that level). */
    public static int maxDistance() {
        return ChunkLevel.MAX_LEVEL - ChunkLevel.byStatus(ChunkStatus.FULL);
    }

    /**
     * 1.16's {@code engine.runUpdates(max, skyLight, skipEdges)}: 1.20 runs all pending light updates at once (the limit and flags are gone); the
     * answer is what 1.16 answered, the part of the budget left over.
     */
    public static int runUpdates(LevelLightEngine engine, int maxUpdates, boolean doSkyLight, boolean skipEdgeLightPropagation) {
        int done = engine.runLightUpdates();
        return Math.max(0, maxUpdates - done);
    }

    /** 1.16's {@code chunk.setLastSaveTime(time)}: 1.17 dropped the time (the game never read it back); nothing to keep. */
    public static void setLastSaveTime(ChunkAccess chunk, long time) {
    }
}
