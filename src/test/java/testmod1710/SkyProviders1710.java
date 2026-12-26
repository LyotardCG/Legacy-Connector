package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;

/** A mod's dimension with its own horizon and map markers, and one that keeps the defaults. */
public final class SkyProviders1710 {
    private SkyProviders1710() {}

    public static class Plain extends WorldProvider {
        @Override
        public String getDimensionName() {
            return "plain";
        }
    }

    public static class Own extends Plain {
        @Override
        public double getHorizon() {
            return 0.0D;
        }

        @Override
        public boolean shouldMapSpin(String entity, double x, double z, double rotation) {
            return entity.equals("Steve") && x == 1 && z == 2 && rotation == 98;
        }
    }
}
