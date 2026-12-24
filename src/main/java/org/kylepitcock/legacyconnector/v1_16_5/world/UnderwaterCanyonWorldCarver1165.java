package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import java.util.BitSet;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.apache.commons.lang3.mutable.MutableBoolean;

/**
 * 1.16's {@code UnderwaterCanyonWorldCarver} (1.18 dropped it: aquifers fill the game's carvers), the stand-in of forward stage A1 a 1.16 mod's carver extends:
 * 1.16's canyon carving, never stopped by water, carving water, magma and obsidian below the sea ({@link UnderwaterCarving1165}).
 */
public class UnderwaterCanyonWorldCarver1165 extends CanyonWorldCarver1165 {
    public UnderwaterCanyonWorldCarver1165(Codec<?> legacyCodec) {
        super(legacyCodec);
        replaceableBlocks = UnderwaterCarving1165.replaceable();
    }

    /** 1.16: an underwater carver is never stopped by water. */
    @Override
    protected boolean hasWater(ChunkAccess chunk, int chunkX, int chunkZ, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        return false;
    }

    @Override
    protected boolean carveBlock(ChunkAccess chunk, Function<BlockPos, Biome> biomes, BitSet carvingMask, Random random, BlockPos.MutableBlockPos pos,
            BlockPos.MutableBlockPos above, BlockPos.MutableBlockPos below, int seaLevel, int chunkX, int chunkZ, int x, int z, int localX, int y, int localZ,
            MutableBoolean reachedSurface) {
        return UnderwaterCarving1165.carveBlock(this, chunk, carvingMask, random, pos, seaLevel, chunkX, chunkZ, x, z, localX, y, localZ);
    }
}
