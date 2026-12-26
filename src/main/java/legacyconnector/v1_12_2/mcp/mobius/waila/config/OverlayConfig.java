package legacyconnector.v1_12_2.mcp.mobius.waila.config;

import legacyconnector.v1_12_2.mcp.mobius.waila.api.impl.ConfigHandler;
import legacyconnector.v1_12_2.mcp.mobius.waila.utils.Constants;

/**
 * Waila's place, size and colours of its box, at the values of a fresh install; mods draw their own tooltip parts in {@link #fontcolor}. The
 * box itself is Jade's and has Jade's colours.
 */
public class OverlayConfig {
    public static int posX = 5000;
    public static int posY = 100;
    public static int alpha;
    public static int bgcolor;
    public static int gradient1;
    public static int gradient2;
    public static int fontcolor;
    public static float scale = 1.0F;

    static {
        updateColors();
    }

    public static void updateColors() {
        ConfigHandler config = ConfigHandler.instance();
        int percent = config.getConfig("general", Constants.CFG_WAILA_ALPHA, 80);
        alpha = percent == 100 ? 255 : percent == 0 ? 0x1000000 : (int) (percent / 100.0F * 256.0F) << 24;
        bgcolor = alpha + config.getConfig("general", Constants.CFG_WAILA_BGCOLOR, 0x100010);
        gradient1 = alpha + config.getConfig("general", Constants.CFG_WAILA_GRADIENT1, 0x5000FF);
        gradient2 = alpha + config.getConfig("general", Constants.CFG_WAILA_GRADIENT2, 0x28007F);
        fontcolor = config.getConfig("general", Constants.CFG_WAILA_FONTCOLOR, 0xA0A0A0);
    }
}
