package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.block.BlockDaylightDetector;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's sensor built on the game's, as backports of the inverted one are. */
public final class Sensors1710 {
    private Sensors1710() {}

    /** Only counts what its tile entity asks. */
    public static class Inverted extends BlockDaylightDetector {
        public int asked;

        @Override
        public void func_149957_e(World world, int x, int y, int z) {
            asked++;
        }
    }

    /** An icon that only has a name. */
    public record Named(String name) implements IIcon {
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override public float getMinU() { return 0; }
        @Override public float getMaxU() { return 1; }
        @Override public float getInterpolatedU(double u) { return 0; }
        @Override public float getMinV() { return 0; }
        @Override public float getMaxV() { return 1; }
        @Override public float getInterpolatedV(double v) { return 0; }
        @Override public String getIconName() { return name; }
    }
}
