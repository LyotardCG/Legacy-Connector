package org.kylepitcock.legacyconnector.v1_16_5.client;

import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;

/**
 * The key binding list of 1.16.5 mods (1.17's {@code ControlsScreen}/{@code ControlList}, renamed {@code KeyBindsScreen}/{@code KeyBindsList} by
 * {@code forward/1.17.1/mc-classes.tsv}).
 */
public final class Controls1165 {
    private Controls1165() {}

    /**
     * {@code KeyBindsList.Entry.refreshEntry()} of a legacy entry ({@code forward/1.16.5/mc-defaults.tsv}): 1.21.1 asks every entry to update its
     * buttons after a key changed. A 1.16 entry updated its buttons while drawing, so there is nothing to do.
     */
    public static void refreshEntry(Object entry) {}

    /** {@code ControlsScreen.controlList} (1.18: {@code KeyBindsScreen.keyBindsList}, private, widened by the access transformer). */
    public static KeyBindsList controlList(KeyBindsScreen screen) {
        return screen.keyBindsList;
    }

    /**
     * {@code controlList = list}: a mod that builds the screen itself puts its own list there; the screen's resizing and key reset then act on it, as
     * 1.16's screen did.
     */
    public static void setControlList(KeyBindsScreen screen, KeyBindsList list) {
        screen.keyBindsList = list;
    }
}
