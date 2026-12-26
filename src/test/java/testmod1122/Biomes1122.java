package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeSwamp;

/** Biomes of a 1.12.2 mod. */
public final class Biomes1122 {
    private Biomes1122() {}

    public static class Plain extends Biome {
        public Plain(float temperature, float rainfall) {
            super(new BiomeProperties("Plain").setTemperature(temperature).setRainfall(rainfall));
        }
    }

    public static class PinkSwamp extends BiomeSwamp {
        public PinkSwamp() {
            super(new BiomeProperties("Pink"));
        }

        @Override
        public int getGrassColorAtPos(BlockPos pos) {
            return 0xFF00FF;
        }
    }
}
