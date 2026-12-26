package org.kylebeep.legacyconnector.v1_17_1.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/** 1.17's {@code BaseStoneSource} (gone in 1.18): the plain stone a chunk generator fills a place with (a mod's lake closes its walls with it). */
public interface BaseStoneSource1171 {
    BlockState getBaseBlock(int x, int y, int z);

    default BlockState getBaseBlock(BlockPos pos) {
        return getBaseBlock(pos.getX(), pos.getY(), pos.getZ());
    }

    /** {@code ChunkGenerator.getBaseStoneSource()}: the generator's default block; where that is stone, deepslate below y 0. */
    static BaseStoneSource1171 of(ChunkGenerator generator) {
        BlockState stone = generator instanceof NoiseBasedChunkGenerator noise ? noise.generatorSettings().value().defaultBlock() : Blocks.STONE.defaultBlockState();
        return (x, y, z) -> y < 0 && stone.is(Blocks.STONE) ? Blocks.DEEPSLATE.defaultBlockState() : stone;
    }
}
