package legacyconnector.v1_12_2.net.minecraft.world.gen;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_12_2.net.minecraft.util.IProgressUpdate;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.IChunkProvider;

/**
 * 1.8's {@code IChunkProvider}: until 1.9 one interface was both the chunks of a world and the generator of a dimension. A 1.8 mod class that
 * implements it implements this one here (loader: {@code ChunkProviders189}), so the mod's own object is the 1.12 {@link IChunkGenerator} the layer
 * hosts: the 1.12 members below call the mod's 1.8 methods. The 1.8 members have defaults only so that a class without one of them still loads.
 */
public interface IChunkProvider189 extends IChunkProvider, IChunkGenerator {
    // ------------------------------------------------------------------ 1.8 members 1.12's IChunkProvider lacks

    default boolean chunkExists(int x, int z) {
        return true;
    }

    default Chunk provideChunk(BlockPos pos) {
        return provideChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    default void populate(IChunkProvider provider, int x, int z) {
    }

    default boolean populateChunk(IChunkProvider provider, Chunk chunk, int x, int z) {
        return false;
    }

    default boolean saveChunks(boolean all, IProgressUpdate progress) {
        return true;
    }

    default void flushToDisk() {
    }

    default boolean canSave() {
        return true;
    }

    default int getLoadedChunkCount() {
        return 0;
    }

    default BlockPos getNearestStructurePos(World world, String structureName, BlockPos position) {
        return null;
    }

    // ------------------------------------------------------------------ 1.12's generator

    @Override
    default Chunk generateChunk(int x, int z) {
        return provideChunk(x, z);
    }

    /** The layer passes the world's provider itself ({@link #populate(IChunkProvider, int, int)}); a call without one gets this generator. */
    @Override
    default void populate(int x, int z) {
        populate(this, x, z);
    }

    @Override
    default boolean generateStructures(Chunk chunk, int x, int z) {
        return populateChunk(this, chunk, x, z);
    }

    @Override
    default List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
        return List.of();
    }

    @Override
    default BlockPos getNearestStructurePos(World world, String structureName, BlockPos position, boolean findUnexplored) {
        return getNearestStructurePos(world, structureName, position);
    }

    @Override
    default void recreateStructures(Chunk chunk, int x, int z) {
    }

    @Override
    default boolean isInsideStructure(World world, String structureName, BlockPos pos) {
        return false;
    }

    // ------------------------------------------------------------------ 1.12's provider

    @Override
    default Chunk getLoadedChunk(int x, int z) {
        return chunkExists(x, z) ? provideChunk(x, z) : null;
    }

    @Override
    default boolean isChunkGeneratedAt(int x, int z) {
        return chunkExists(x, z);
    }

    @Override
    default boolean tick() {
        return false;
    }

    @Override
    default String makeString() {
        return getClass().getSimpleName();
    }
}
