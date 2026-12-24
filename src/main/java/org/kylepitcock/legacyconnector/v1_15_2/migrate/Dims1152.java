package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

/**
 * Calls of Minecraft 1.15.2's dimension API ({@code forward/1.15.2/mc-calls.tsv}): {@code world.getDimension()}, {@code server.getLevel(DimensionType)},
 * {@code entity.dimension}, {@code changeDimension(DimensionType, ...)}. A 1.15 {@code DimensionType} is {@link LegacyDimensionType1152}, a level key.
 */
public final class Dims1152 {
    private Dims1152() {}

    /** {@code world.getDimension()} on any level reader: the level's {@link LegacyDimension1152} (a generation region answers its level's). */
    public static LegacyDimension1152 dimension(LevelReader reader) {
        Level level = levelOf(reader);
        return level == null ? null : LegacyDimension1152.viewOf(level);
    }

    static Level levelOf(LevelReader reader) {
        if (reader instanceof Level l) return l;
        if (reader instanceof WorldGenRegion r) return r.getLevel();
        if (reader instanceof net.minecraft.world.level.ServerLevelAccessor s) return s.getLevel();
        return null;
    }

    /** {@code server.getLevel(DimensionType)}: the level of the key (null when the server has none, as 1.21.1 answers). */
    public static ServerLevel getLevel(MinecraftServer server, LegacyDimensionType1152 type) {
        return type == null ? null : server.getLevel(type.key());
    }

    /** {@code entity.dimension} (a 1.15 field): the type of the level the entity is in. */
    public static LegacyDimensionType1152 entityDimension(Entity entity) {
        return LegacyDimensionType1152.of(entity.level());
    }

    /** Writes of {@code entity.dimension}: 1.15's teleport code set it before moving the entity; the level decides now, so nothing to keep. */
    public static void setEntityDimension(Entity entity, LegacyDimensionType1152 type) {}

    /** The level key of a 1.15 dimension type (an {@code =args} token for calls that take a key since 1.16). */
    public static ResourceKey<Level> key(LegacyDimensionType1152 type) {
        return type == null ? Level.OVERWORLD : type.key();
    }

    /** {@code entity.changeDimension(DimensionType)} (1.15; 1.16 takes the target level). */
    public static Entity changeDimension(Entity entity, LegacyDimensionType1152 type) {
        ServerLevel target = target(entity, type);
        return target == null ? null : org.kylepitcock.legacyconnector.v1_20_1.migrate.ApiCompat.changeDimension(entity, target, null);
    }

    /** {@code entity.changeDimension(DimensionType, ITeleporter)} of Forge 1.15: the Forge 1.16 form with the target level. */
    public static Entity changeDimension(Entity entity, LegacyDimensionType1152 type, legacyconnector.v1_20_1.net.minecraftforge.common.util.ITeleporter teleporter) {
        ServerLevel target = target(entity, type);
        return target == null ? null : org.kylepitcock.legacyconnector.v1_20_1.migrate.ApiCompat.changeDimension(entity, target, teleporter);
    }

    private static ServerLevel target(Entity entity, LegacyDimensionType1152 type) {
        if (type == null || entity.level().isClientSide()) return null;
        MinecraftServer server = entity.getServer();
        return server == null ? null : server.getLevel(type.key());
    }
}
