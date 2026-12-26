package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** The background behind an old mod's screen: the numbers are those of {@code Screen.renderBackground} in the versions' own bytecode. */
class LegacyScreenBackground1201Test {
    @Test
    void theGradientAndTheDirtHaveTheOldNumbers() {
        assertEquals(0xC0101010, LegacyScreenBackground1201.GRADIENT_TOP);
        assertEquals(0xD0101010, LegacyScreenBackground1201.GRADIENT_BOTTOM);
        assertEquals(64, MenuDirt1192.GAME.shade(), "1.16.5 to 1.19.2; 1.20.1 has 0.25");
    }

    @Test
    void theGamesScreensAndThoseOfNoOldJarKeepTheirs() {
        assertFalse(LegacyScreenBackground1201.old(net.minecraft.client.gui.screens.options.OptionsScreen.class));
        assertFalse(LegacyScreenBackground1201.old(net.minecraft.client.gui.screens.TitleScreen.class));
        assertFalse(LegacyScreenBackground1201.old(Native.class), "a native mod's screen");
    }

    private abstract static class Native extends net.minecraft.client.gui.screens.Screen {
        Native() {
            super(null);
        }
    }
}
