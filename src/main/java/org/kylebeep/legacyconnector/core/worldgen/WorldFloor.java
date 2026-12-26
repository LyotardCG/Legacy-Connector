package org.kylebeep.legacyconnector.core.worldgen;

/**
 * What a legacy world (1.7.10 and 1.12.2 family) answers below its lowest build height and for a column without a block.
 *
 * <p>The old games had air below y=0. A running level answers one bedrock layer there all the same: legacy code scans down "while air" with no
 * lower bound and froze the game in a world without a floor. A world generator must not see that layer directly under the world: in the End's
 * void the surface is y=0, and a generator that asks whether the block under it is solid (nearly every structure does) got a yes and built its
 * structure there, which the old game's air prevented (#307). While a chunk generates the layer is therefore {@value #SCAN_ROOM} blocks deeper:
 * the scans still end, and what is built down there is outside the world.
 */
public final class WorldFloor {
    public static final int INSIDE = 0, FLOOR = 1, BELOW = 2;
    /** How far below the world a generator's downward scan runs before it meets the layer that ends it. */
    static final int SCAN_ROOM = 256;
    /** {@code getTopSolidOrLiquidBlock} and {@code getPrecipitationHeight} of a column without such a block, in both old games. */
    public static final int NO_BLOCK = -1;

    /** The old generators' uneven floor: bedrock where {@code y <= nextInt(5)}. */
    private static final int OLD_FLOOR = 5;

    private WorldFloor() {}

    /**
     * Whether bedrock an old surface routine puts at {@code y} is the floor of the old world, in a world that goes on below y=0: a mod that redoes a
     * column's surface in Forge's surface event does it with a copy of the game's own routine, floor included (Forge's event had no other way to
     * keep it). Here it would lie as a second bedrock layer in the middle of the rock; what is there stays.
     */
    public static boolean oldFloor(int y, int min) {
        return min < 0 && y >= 0 && y < OLD_FLOOR;
    }

    /** Where {@code y} is in a world whose lowest block is at {@code min}: {@link #INSIDE}, in the emulated {@link #FLOOR} or {@link #BELOW} (air). */
    public static int at(int y, int min, boolean generating) {
        if (y >= min) return INSIDE;
        return y == (generating ? min - 1 - SCAN_ROOM : min - 1) ? FLOOR : BELOW;
    }
}
