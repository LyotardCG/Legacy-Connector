package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.BiomeSource;

/** 1.15's {@code TheEndLevelSource} (MCP {@code EndChunkGenerator}): islands where the biome source's height is high. */
public class LegacyEndGenerator1152 extends LegacyNoiseGenerator1152 {
    private final BlockPos dimensionSpawnPosition;

    public LegacyEndGenerator1152(LevelAccessor level, BiomeSource source, LegacyEndSettings1152 settings) {
        super(level, source, 8, 4, 128, settings, true);
        this.dimensionSpawnPosition = settings == null ? null : settings.getSpawnPosition();
    }

    @Override
    protected void fillNoiseColumn(double[] column, int x, int z) {
        fillNoiseColumn(column, x, z, 1368.824D, 684.412D, 17.110300000000002D, 4.277575000000001D, 64, -3000);
    }

    @Override
    protected double[] getDepthAndScale(int x, int z) {
        return new double[] {Generation1152.heightValue(biomeSource, seed, x, z), 0.0D};
    }

    @Override
    protected double getYOffset(double depth, double scale, int y) {
        return 8.0D - depth;
    }

    @Override
    protected double getTopSlideStart() {
        return (int) super.getTopSlideStart() / 2;
    }

    @Override
    protected double getBottomSlideStart() {
        return 8.0D;
    }

    public BlockPos getDimensionSpawnPosition() {
        return dimensionSpawnPosition;
    }

    @Override
    public int getSpawnHeight() {
        return 50;
    }

    @Override
    public int baseSeaLevel() {
        return 0;
    }
}
