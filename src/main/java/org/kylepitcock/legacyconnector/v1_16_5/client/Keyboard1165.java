package org.kylepitcock.legacyconnector.v1_16_5.client;

import net.minecraft.client.KeyboardHandler;

/**
 * Forward stage A1, 1.16's {@code KeyboardListener.sendRepeatsToGui} (Mojang: {@code KeyboardHandler}). A screen got held-key repeats only while
 * the flag was on, so a text field switched it on while it had focus; 1.19.3 removed the flag and always sends the repeats. Reading it answers that,
 * and writing it changes nothing.
 */
public final class Keyboard1165 {
    private Keyboard1165() {
    }

    public static boolean sendRepeatsToGui(KeyboardHandler handler) {
        return true;
    }

    public static void setSendRepeatsToGui(KeyboardHandler handler, boolean value) {
    }
}
