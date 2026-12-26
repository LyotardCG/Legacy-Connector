package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

/**
 * Forge 36 (1.16.5) chunk members that 1.17-1.21 moved or reshaped (stage A1 rows in {@code forward/1.16.5/mc-calls.tsv}, "chunk entity queries and
 * chunk access (round 10, fork B)"). 1.17 moved entities out of chunks into the level; a chunk's entity queries ask the level for the entities in the box
 * whose chunk is this one, as 1.16's chunk answered from its own sections.
 */
public final class ChunkQueries1165 {
    private ChunkQueries1165() {}

    /** {@code chunk.getEntities(except, box, out, filter)}: the entities of this chunk in the box (multipart parts included, as 1.16). */
    public static void getEntities(LevelChunk chunk, Entity except, AABB box, List<Entity> out, Predicate<? super Entity> filter) {
        Level level = chunk.getLevel();
        if (level == null) return;
        for (Entity e : level.getEntities(except, box, e -> inChunk(chunk, e) && (filter == null || filter.test(e)))) out.add(e);
    }

    /** {@code chunk.getEntitiesOfClass(type, box, out, filter)}. */
    @SuppressWarnings("unchecked")
    public static <T extends Entity> void getEntitiesOfClass(LevelChunk chunk, Class<? extends T> type, AABB box, List<T> out, Predicate<? super T> filter) {
        Level level = chunk.getLevel();
        if (level == null) return;
        for (Entity e : level.getEntitiesOfClass(type, box, e -> inChunk(chunk, e) && (filter == null || filter.test(e)))) out.add((T) e);
    }

    /** {@code chunk.getEntities(entityType, box, out, filter)}: this chunk's entities of that type in the box (any type when it is null, as 1.16). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void getEntitiesOfType(LevelChunk chunk, net.minecraft.world.entity.EntityType<?> type, AABB box, List out, Predicate filter) {
        Level level = chunk.getLevel();
        if (level == null) return;
        net.minecraft.world.level.entity.EntityTypeTest<Entity, ?> test = type != null ? (net.minecraft.world.level.entity.EntityTypeTest) type
                : net.minecraft.world.level.entity.EntityTypeTest.forClass(Entity.class);
        for (Entity e : level.getEntities(test, box, e -> inChunk(chunk, e) && (filter == null || filter.test(e)))) out.add(e);
    }

    private static boolean inChunk(LevelChunk chunk, Entity e) {
        Entity root = e instanceof net.neoforged.neoforge.entity.PartEntity<?> part ? part.getParent() : e;
        return root.chunkPosition().equals(chunk.getPos());
    }

    /** {@code chunk.getLights()}: the positions of the light-emitting blocks of the chunk. */
    public static Stream<BlockPos> getLights(ChunkAccess chunk) {
        Stream.Builder<BlockPos> out = Stream.builder();
        chunk.findBlockLightSources((pos, state) -> out.add(pos.immutable()));
        return out.build();
    }

    /** {@code new ImposterProtoChunk(chunk)}: 1.16's wrapper read through to the chunk and dropped writes (1.18 says so with a flag). */
    public static ImposterProtoChunk imposter(LevelChunk chunk) {
        return new ImposterProtoChunk(chunk, false);
    }
}
