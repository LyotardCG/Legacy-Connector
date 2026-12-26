package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import org.junit.jupiter.api.Test;

/** The frame {@code Minecraft.setLevel} draws before there is a level: mods written for 1.14 to 1.20.1 saw a progress screen in it, not "loading terrain". */
class FrameBeforeLevel1201Test {
    @Test
    void loadingTerrainIsSeenOnlyWithALevel() {
        ReceivingLevelScreen terrain = new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER);
        assertInstanceOf(ProgressScreen.class, Forge1201Client.screenThen(terrain, false));
        assertSame(terrain, Forge1201Client.screenThen(terrain, true));
        assertSame(null, Forge1201Client.screenThen(null, false));
    }
}
