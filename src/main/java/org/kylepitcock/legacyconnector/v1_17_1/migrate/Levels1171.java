package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;

/** Level calls of Minecraft 1.17.1 that 1.18 changed (forward stage A2, {@code forward/1.17.1/mc-calls.tsv}). */
public final class Levels1171 {
    private Levels1171() {
    }

    /** {@code level.getBiome(pos)} answered the biome; 1.18.2 answers its holder. */
    public static Biome getBiome(LevelReader level, BlockPos pos) {
        return level.getBiome(pos).value();
    }
}
