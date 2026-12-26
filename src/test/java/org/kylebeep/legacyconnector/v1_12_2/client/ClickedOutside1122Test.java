package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.SidePanelGui;

/** A click on a screen's own side panel is not outside: the hosting screen asks the screen, as 1.12.2's mouse methods did. */
class ClickedOutside1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theScreenSaysWhatIsOutside() throws ReflectiveOperationException {
        var gui = Allocated.of(SidePanelGui.class);
        gui.mcc$setSize(176, 166);
        gui.mcc$setOrigin(100, 50);
        var screen = Allocated.of(LegacyContainerScreen1122.class);
        Allocated.set(screen, LegacyContainerScreen1122.class, "legacy", gui);
        var ask = AbstractContainerScreen.class.getDeclaredMethod("hasClickedOutside", double.class, double.class, int.class, int.class, int.class);
        ask.setAccessible(true);
        assertFalse((boolean) ask.invoke(screen, 90.5, 60.0, 100, 50, 0), "the panel");
        assertTrue((boolean) ask.invoke(screen, 70.5, 60.0, 100, 50, 0), "left of the panel");
        assertFalse((boolean) ask.invoke(screen, 275.9, 215.9, 100, 50, 0), "the last pixel inside");
        assertTrue((boolean) ask.invoke(screen, 276.0, 215.0, 100, 50, 0), "right of the screen");
    }
}
