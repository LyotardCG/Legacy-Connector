package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.15's {@code ChunkGeneratorSettings} (MCP {@code GenerationSettings}; 1.16 made them the data-driven noise settings): the blocks a generator fills with,
 * the bedrock layers and the spacing of the structures. The layer's 1.15 generators read the blocks and the bedrock; the spacings are only kept for the
 * mod (1.21.1 takes a structure's spacing from its structure set).
 */
public class LegacyGeneratorSettings1152 {
    protected int villagesSpacing = 32;
    protected int villagesSeparation = 8;
    protected int monumentsSpacing = 32;
    protected int monumentsSeparation = 5;
    protected int strongholdsDistance = 32;
    protected int strongholdsCount = 128;
    protected int strongholdsSpread = 3;
    protected int templesSpacing = 32;
    protected int templesSeparation = 8;
    protected int oceanRuinSpacing = 16;
    protected int oceanRuinSeparation = 8;
    protected int endCitySpacing = 20;
    protected int endCitySeparation = 11;
    protected int shipwreckSpacing = 16;
    protected int shipwreckSeparation = 8;
    protected int woodlandMansionSpacing = 80;
    protected int woodlandMangionSeparation = 20;
    protected BlockState defaultBlock = Blocks.STONE.defaultBlockState();
    protected BlockState defaultFluid = Blocks.WATER.defaultBlockState();

    public int getVillagesSpacing() {
        return villagesSpacing;
    }

    public int getVillagesSeparation() {
        return villagesSeparation;
    }

    public int getMonumentsSpacing() {
        return monumentsSpacing;
    }

    public int getMonumentsSeparation() {
        return monumentsSeparation;
    }

    public int getStrongholdsDistance() {
        return strongholdsDistance;
    }

    public int getStrongholdsCount() {
        return strongholdsCount;
    }

    public int getStrongholdsSpread() {
        return strongholdsSpread;
    }

    public int getTemplesSpacing() {
        return templesSpacing;
    }

    public int getTemplesSeparation() {
        return templesSeparation;
    }

    public int getOceanRuinSpacing() {
        return oceanRuinSpacing;
    }

    public int getOceanRuinSeparation() {
        return oceanRuinSeparation;
    }

    public int getEndCitySpacing() {
        return endCitySpacing;
    }

    public int getEndCitySeparation() {
        return endCitySeparation;
    }

    public int getShipwreckSpacing() {
        return shipwreckSpacing;
    }

    public int getShipwreckSeparation() {
        return shipwreckSeparation;
    }

    public int getWoodlandMansionSpacing() {
        return woodlandMansionSpacing;
    }

    public int getWoodlandMangionSeparation() {
        return woodlandMangionSeparation;
    }

    public BlockState getDefaultBlock() {
        return defaultBlock;
    }

    public BlockState getDefaultFluid() {
        return defaultFluid;
    }

    public void setDefaultBlock(BlockState state) {
        this.defaultBlock = state;
    }

    public void setDefaultFluid(BlockState state) {
        this.defaultFluid = state;
    }

    /** The highest layer of the bedrock roof; 0: none. */
    public int getBedrockRoofPosition() {
        return 0;
    }

    /** The lowest layer of the bedrock floor; 256: none. */
    public int getBedrockFloorPosition() {
        return 256;
    }
}
