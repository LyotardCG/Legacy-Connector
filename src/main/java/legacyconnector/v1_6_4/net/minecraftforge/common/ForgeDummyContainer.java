package legacyconnector.v1_6_4.net.minecraftforge.common;

import legacyconnector.v1_7_10.net.minecraftforge.common.ForgeModContainer;

/**
 * Forge's own settings under the name they had until 1.6.4 (1.7.10: {@link ForgeModContainer}). The fields are 1.6.4's with 1.6.4's defaults, not 1.7.10's:
 * {@link #blendRanges} was indexed by the four render distance settings (0 far to 3 tiny), which is what {@code GameSettings.renderDistance} answers to these mods.
 */
public class ForgeDummyContainer extends ForgeModContainer {
    public static int clumpingThreshold = 64;
    /** 1.5.2: furnaces keep the sides of old (top fuel, bottom output). */
    public static boolean legacyFurnaceSides = false;
    public static boolean removeErroringEntities = false;
    public static boolean removeErroringTileEntities = false;
    public static boolean disableStitchedFileSaving = false;
    public static boolean forceDuplicateFluidBlockCrash = true;
    public static boolean fullBoundingBoxLadders = false;
    public static double zombieSummonBaseChance = 0.1D;
    public static int[] blendRanges = {20, 15, 10, 5};
    public static float zombieBabyChance = 0.05F;
    public static boolean shouldSortRecipies = false;
}
