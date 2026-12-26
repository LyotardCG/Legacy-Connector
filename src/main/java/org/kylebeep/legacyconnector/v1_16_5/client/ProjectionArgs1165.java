package org.kylebeep.legacyconnector.v1_16_5.client;

import net.minecraft.client.Camera;

/**
 * The arguments of 1.15-1.16.5 {@code GameRenderer.getProjectionMatrix(camera, partialTick, useFovSetting)} for a hook of 1.21.1's
 * {@code getProjectionMatrix(fov)}: every caller asks {@code getFov(camera, partialTick, useFovSetting)} for that angle first (the world with the
 * player's setting, the hand without), so they are the ones of the last call. Only read; render thread.
 */
public final class ProjectionArgs1165 {
    private ProjectionArgs1165() {}

    private static Camera camera;
    private static float partialTick;
    private static boolean useFovSetting = true;

    public static void remember(Camera from, float tick, boolean setting) {
        camera = from;
        partialTick = tick;
        useFovSetting = setting;
    }

    public static Camera camera() {
        return camera != null ? camera : net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera();
    }

    public static float partialTick() {
        return partialTick;
    }

    public static boolean useFovSetting() {
        return useFovSetting;
    }
}
