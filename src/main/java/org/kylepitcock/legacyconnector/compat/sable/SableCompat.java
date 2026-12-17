package org.kylepitcock.legacyconnector.compat.sable;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.world.level.ChunkPos;
import org.kylepitcock.legacyconnector.core.ExtraChunks;

/**
 * PACK COMPAT (Sable, used by Create Aeronautics): ships keep their blocks in plot chunks of their own, outside the chunk map. Sable answers
 * single-chunk lookups itself (see core {@code ReadyChunks}); for the legacy lists of every loaded chunk this source adds each loaded
 * chunk of every ship plot of the level. Only loaded while Sable is.
 */
public final class SableCompat {
    private SableCompat() {}

    /** Sable's fast level view (ship collision, physics) keeps its level in a private field. */
    private static final java.lang.reflect.Field ACCELERATOR_LEVEL = acceleratorLevel();

    private static java.lang.reflect.Field acceleratorLevel() {
        try {
            var f = dev.ryanhcode.sable.util.LevelAccelerator.class.getDeclaredField("level");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    public static void init() {
        if (ACCELERATOR_LEVEL != null) {
            org.kylepitcock.legacyconnector.core.LevelViews.register(getter -> {
                if (!(getter instanceof dev.ryanhcode.sable.util.LevelAccelerator)) return null;
                try {
                    return (net.minecraft.world.level.LevelAccessor) ACCELERATOR_LEVEL.get(getter);
                } catch (IllegalAccessException e) {
                    return null;
                }
            });
        }
        // a ship's blocks measure distances from where the ship shows in the world
        org.kylepitcock.legacyconnector.core.WorldPositions.register(new org.kylepitcock.legacyconnector.core.WorldPositions.Projector() {
            @Override
            public net.minecraft.world.phys.Vec3 project(net.minecraft.world.level.Level level, net.minecraft.world.phys.Vec3 pos) {
                return dev.ryanhcode.sable.companion.SableCompanion.INSTANCE.projectOutOfSubLevel(level, pos);
            }

            @Override
            public net.minecraft.world.phys.Vec3 toFrame(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos anchor,
                    net.minecraft.world.phys.Vec3 worldPoint) {
                var ship = dev.ryanhcode.sable.companion.SableCompanion.INSTANCE.getContaining(level, anchor);
                return ship == null ? worldPoint : ship.logicalPose().transformPositionInverse(worldPoint);
            }
        });
        ExtraChunks.register((level, out) -> {
            SubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container == null) return;
            for (var subLevel : container.getAllSubLevels()) {
                var plot = subLevel == null ? null : subLevel.getPlot();
                if (plot == null) continue;
                ChunkPos min = plot.getChunkMin(), max = plot.getChunkMax();
                for (int x = min.x; x <= max.x; x++) {
                    for (int z = min.z; z <= max.z; z++) {
                        var chunk = container.getChunk(new ChunkPos(x, z));
                        if (chunk != null) out.accept(chunk);
                    }
                }
            }
        });
    }
}
