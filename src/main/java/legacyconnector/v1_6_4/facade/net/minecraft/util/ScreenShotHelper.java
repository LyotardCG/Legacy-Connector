package legacyconnector.v1_6_4.facade.net.minecraft.util;

import java.io.File;

/**
 * Facade of the 1.7.10 shim's {@code ScreenShotHelper} for 1.6.4 and older mods, whose methods answer the chat line as a plain string. See {@code Hierarchy.facadeOf}.
 * Never instantiated.
 */
public final class ScreenShotHelper {
    private ScreenShotHelper() {}

    /** Saves the picture on the screen as {@code <gameDirectory>/screenshots/<date>.png}; the file is there when this returns. */
    public static String saveScreenshot(File gameDirectory, int width, int height) {
        return func_74292_a(gameDirectory, null, width, height);
    }

    /**
     * The same under a file name of the caller's. The game's window is read back at its own size: width and height were the display's size in every version, and the
     * picture the modern game drew is in its main render target, not in the bound frame buffer.
     */
    public static String func_74292_a(File gameDirectory, String name, int width, int height) {
        try {
            File dir = new File(gameDirectory, "screenshots");
            dir.mkdir();
            File file = name == null ? legacyconnector.v1_7_10.net.minecraft.util.ScreenShotHelper.getTimestampedPNGFileForDirectory(dir) : new File(dir, name);
            try (var image = net.minecraft.client.Screenshot.takeScreenshot(net.minecraft.client.Minecraft.getInstance().getMainRenderTarget())) {
                image.writeToFile(file);
            }
            return "Saved screenshot as " + file.getName();
        } catch (Exception e) {
            e.printStackTrace();
            return "Failed to save: " + e;
        }
    }
}
