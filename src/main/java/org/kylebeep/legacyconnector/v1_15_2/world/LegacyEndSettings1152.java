package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.core.BlockPos;

/** 1.15's {@code TheEndGeneratorSettings} (MCP {@code EndGenerationSettings}). */
public class LegacyEndSettings1152 extends LegacyGeneratorSettings1152 {
    private BlockPos spawnPosition;

    public LegacyEndSettings1152 setSpawnPosition(BlockPos pos) {
        this.spawnPosition = pos;
        return this;
    }

    public BlockPos getSpawnPosition() {
        return spawnPosition;
    }
}
