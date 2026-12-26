package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;

/** 1.15's {@code NetherLevelSource} (MCP {@code NetherChunkGenerator}): caverns between two shelves, 128 blocks high. */
public class LegacyNetherGenerator1152 extends LegacyNoiseGenerator1152 {
    private final double[] yOffsets;

    public LegacyNetherGenerator1152(Level level, BiomeSource source, LegacyNetherSettings1152 settings) {
        super(level, source, 4, 8, 128, settings, false);
        int size = getNoiseSizeY();
        this.yOffsets = new double[size];
        for (int y = 0; y < size; y++) {
            yOffsets[y] = Math.cos(y * Math.PI * 6.0D / size) * 2.0D;
            double edge = y > size / 2 ? size - 1 - y : y;
            if (edge < 4.0D) {
                edge = 4.0D - edge;
                yOffsets[y] -= edge * edge * edge * 10.0D;
            }
        }
    }

    @Override
    protected void fillNoiseColumn(double[] column, int x, int z) {
        fillNoiseColumn(column, x, z, 684.412D, 2053.236D, 8.555150000000001D, 34.2206D, 3, -10);
    }

    @Override
    protected double[] getDepthAndScale(int x, int z) {
        return new double[] {0.0D, 0.0D};
    }

    @Override
    protected double getYOffset(double depth, double scale, int y) {
        return yOffsets[y];
    }

    @Override
    public int getSpawnHeight() {
        return 64;
    }

    @Override
    public int baseGenDepth() {
        return 128;
    }

    @Override
    public int baseSeaLevel() {
        return 32;
    }
}
