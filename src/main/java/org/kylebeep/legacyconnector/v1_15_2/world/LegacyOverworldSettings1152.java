package org.kylebeep.legacyconnector.v1_15_2.world;

/** 1.15's {@code OverworldGeneratorSettings} (MCP {@code OverworldGenSettings}). */
public class LegacyOverworldSettings1152 extends LegacyGeneratorSettings1152 {
    public int getBiomeSize() {
        return 4;
    }

    public int getRiverSize() {
        return 4;
    }

    public int getFixedBiome() {
        return -1;
    }

    public int getSeaLevel() {
        return 63;
    }

    @Override
    public int getBedrockFloorPosition() {
        return 0;
    }
}
