package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.world.DimensionType;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;

/** A mod's dimension with its own horizon and map markers, and one that keeps the defaults. */
public final class SkyProviders1122 {
    private SkyProviders1122() {}

    public static class Plain extends WorldProvider {
        @Override
        public DimensionType getDimensionType() {
            return null;
        }
    }

    public static class Own extends Plain {
        @Override
        public double getHorizon() {
            return 36.0D;
        }

        @Override
        public boolean shouldMapSpin(String entity, double x, double z, double rotation) {
            return entity.equals("Steve") && x == 1 && z == 2 && rotation == 98;
        }
    }
}
