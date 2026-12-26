package org.kylebeep.legacyconnector.v1_15_2.world;

/** 1.15's {@code NetherGeneratorSettings}: a floor and a roof of bedrock. */
public class LegacyNetherSettings1152 extends LegacyGeneratorSettings1152 {
    @Override
    public int getBedrockFloorPosition() {
        return 0;
    }

    @Override
    public int getBedrockRoofPosition() {
        return 127;
    }
}
