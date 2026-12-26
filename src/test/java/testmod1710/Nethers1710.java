package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProviderHell;

/** A mod's worlds: one built on the Nether's class under an id of its own, one that takes the Nether's place without its class. */
public final class Nethers1710 {
    private Nethers1710() {}

    public static class Own extends WorldProviderHell {
        public Own() {
            dimensionId = 42;
        }

        public float[] table() {
            generateLightBrightnessTable();
            return lightBrightnessTable;
        }
    }

    public static class Replaced extends WorldProvider {
        public Replaced() {
            dimensionId = -1;
        }

        @Override
        public String getDimensionName() {
            return "Replaced";
        }
    }
}
