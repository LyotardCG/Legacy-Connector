package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Client side of {@link RemovedCalls1192}. */
public final class RemovedClientCalls1192 {
    private RemovedClientCalls1192() {}

    /** {@code new BackupConfirmScreen(lastScreen, ...)}: cancelling went back to the screen; 1.21.1 takes what to do. */
    public static Runnable back(Screen lastScreen) {
        return () -> Minecraft.getInstance().setScreen(lastScreen);
    }
}
