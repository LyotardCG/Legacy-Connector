package org.kylebeep.legacyconnector.compat.jade;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.mcp.mobius.waila.api.event.WailaRenderEvent;
import legacyconnector.v1_12_2.mcp.mobius.waila.api.impl.ConfigHandler;
import legacyconnector.v1_12_2.mcp.mobius.waila.overlay.DisplayUtil;
import legacyconnector.v1_12_2.mcp.mobius.waila.utils.Constants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.compat.top.TopNode;

/** Waila's settings and render event for 1.12.2 mods, and The One Probe elements on their way to the client. The drawing itself needs a client. */
class Waila1122ApiTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aListenerCanMoveAndStopTheBox() {
        var event = new WailaRenderEvent.Pre(null, 1, 2, 30, 40);
        assertTrue(event.isCancelable());
        event.setxPos(7);
        assertEquals(7, event.getX());
        event.setCanceled(true);
        assertTrue(event.isCanceled());
        assertFalse(new WailaRenderEvent.Post(1, 2, 3, 4).isCancelable());
    }

    @Test
    void aModSwitchesTheTooltipOff() {
        var config = ConfigHandler.instance();
        assertTrue(config.showTooltip());
        config.setConfig("general", Constants.CFG_WAILA_SHOW, false);
        assertFalse(config.showTooltip());
        config.setConfig("general", Constants.CFG_WAILA_SHOW, true);
        assertTrue(config.showTooltip());
    }

    @Test
    void symbolsAreNotShown() {
        assertEquals("Energy", DisplayUtil.stripSymbols("\u00a7aEnergy"));
    }

    @Test
    void aModsOwnProbeElementCrossesTheNetwork() {
        var back = assertInstanceOf(TopNode.Custom.class, TopNode.decode(TopNode.encode(new TopNode.Custom(12, new byte[] {1, 2, 3}))));
        assertEquals(12, back.id());
        assertArrayEquals(new byte[] {1, 2, 3}, back.data());
    }
}
