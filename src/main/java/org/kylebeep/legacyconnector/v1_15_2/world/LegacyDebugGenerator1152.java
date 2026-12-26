package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.DebugLevelSource;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * 1.15's {@code DebugLevelSource} (MCP {@code DebugChunkGenerator}) as {@code ChunkGeneratorType.DEBUG} makes it: barriers at 60, the grid of every block
 * state at 70. A mod's {@code instanceof} keeps asking for the game's class, which a debug world has.
 */
public class LegacyDebugGenerator1152 extends LegacyChunkGenerator1152 {
    public LegacyDebugGenerator1152(LevelAccessor level, BiomeSource source, LegacyDebugSettings1152 settings) {
        super(level, source, settings);
    }

    @Override
    public void buildSurfaceAndBedrock(WorldGenRegion region, ChunkAccess chunk) {}

    @Override
    public void applyCarvers(BiomeManager biomes, ChunkAccess chunk, GenerationStep.Carving carving) {}

    @Override
    public int getSpawnHeight() {
        return level.getSeaLevel() + 1;
    }

    @Override
    public void applyBiomeDecoration(WorldGenRegion region) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int left = region.getCenter().getMinBlockX(), top = region.getCenter().getMinBlockZ();
        for (int x = left; x < left + 16; x++) {
            for (int z = top; z < top + 16; z++) {
                region.setBlock(pos.set(x, 60, z), Blocks.BARRIER.defaultBlockState(), 2);
                region.setBlock(pos.set(x, 70, z), DebugLevelSource.getBlockStateFor(x, z), 2);
            }
        }
    }

    @Override
    public void fillFromNoise(LevelAccessor level, ChunkAccess chunk) {}

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type) {
        return 0;
    }
}
