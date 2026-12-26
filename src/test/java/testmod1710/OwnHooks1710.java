package testmod1710;

/** Mod classes (outside the layer's packages) with hooks of their own, for ModHooks1710Test. */
public final class OwnHooks1710 {
    private OwnHooks1710() {}

    /** Fire and lava leave it alone. */
    public static class FireProof extends legacyconnector.v1_7_10.net.minecraft.entity.Entity {
        public int fire;
        public int lava;
        public int hits;

        public FireProof(net.minecraft.world.entity.Entity modern) {
            super(modern);
        }

        @Override
        public void dealFireDamage(int amount) {
            fire += amount;
        }

        @Override
        public void setOnFireFromLava() {
            lava++;
        }

        @Override
        public boolean attackEntityFrom(legacyconnector.v1_7_10.net.minecraft.util.DamageSource source, float amount) {
            hits++;
            return true;
        }
    }

    /** Decides about mobs, lightning and snow. */
    public static class DryProvider extends legacyconnector.v1_7_10.net.minecraft.world.WorldProviderSurface {
        public String asked = "";

        @Override
        public void setAllowedSpawnTypes(boolean hostile, boolean peaceful) {
            asked += hostile + "," + peaceful + ";";
        }

        @Override
        public boolean canDoLightning(legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk chunk) {
            return false;
        }

        @Override
        public boolean canDoRainSnowIce(legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk chunk) {
            return false;
        }
    }
}
