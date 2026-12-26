package legacyconnector.v1_7_10.net.minecraft.client.gui;

import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;

/**
 * The GUI-scaled size of the window. Legacy code constructs one every frame to place HUD and screens; the numbers come from
 * the modern window, whose GUI scale is what the player chose, or from the scale a mod has just written and the window does not have yet.
 */
public class ScaledResolution {
    private final int scaledWidth;
    private final int scaledHeight;
    private final double scaledWidthD;
    private final double scaledHeightD;
    private final int scaleFactor;

    public ScaledResolution(Minecraft mc, int displayWidth, int displayHeight) {
        var window = net.minecraft.client.Minecraft.getInstance().getWindow();
        int written = legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings.mcc$get$guiScale(null);
        boolean waiting = written != legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings.mcc$modernGuiScale();
        this.scaleFactor = Math.max(1, waiting ? window.calculateScale(written, net.minecraft.client.Minecraft.getInstance().isEnforceUnicode())
                : (int) window.getGuiScale());
        this.scaledWidthD = (double) window.getWidth() / scaleFactor;
        this.scaledHeightD = (double) window.getHeight() / scaleFactor;
        this.scaledWidth = waiting ? (int) Math.ceil(scaledWidthD) : window.getGuiScaledWidth();
        this.scaledHeight = waiting ? (int) Math.ceil(scaledHeightD) : window.getGuiScaledHeight();
    }

    /** Minecraft 1.7.2's form (1.7.6 passes the client instead): the size comes from the modern window either way. */
    public ScaledResolution(legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings settings, int displayWidth, int displayHeight) {
        this((Minecraft) null, displayWidth, displayHeight);
    }

    public int getScaledWidth() {
        return scaledWidth;
    }

    public int getScaledHeight() {
        return scaledHeight;
    }

    public double getScaledWidth_double() {
        return scaledWidthD;
    }

    public double getScaledHeight_double() {
        return scaledHeightD;
    }

    public int getScaleFactor() {
        return scaleFactor;
    }
}
