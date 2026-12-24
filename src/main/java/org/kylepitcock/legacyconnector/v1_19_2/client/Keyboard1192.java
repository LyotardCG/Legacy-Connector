package org.kylepitcock.legacyconnector.v1_19_2.client;

import net.minecraft.client.KeyboardHandler;

/**
 * Minecraft 1.19.2's {@code KeyboardHandler.sendRepeatsToGui}: whether a held key's repeats reached the open screen (JEI turned it on for its search
 * field). 1.19.3 removed the field and always sends them, so a read answers true and a write changes nothing.
 */
public final class Keyboard1192 {
    private Keyboard1192() {}

    public static boolean sendRepeatsToGui(KeyboardHandler handler) {
        return true;
    }

    public static void setSendRepeatsToGui(KeyboardHandler handler, boolean value) {
        // always on since 1.19.3
    }
}
