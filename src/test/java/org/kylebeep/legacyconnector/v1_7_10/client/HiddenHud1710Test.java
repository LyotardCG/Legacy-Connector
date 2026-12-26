package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraftforge.client.event.RenderGameOverlayEvent;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.RunningGame;

/** F1: the old game did not call its HUD, so no overlay event reached a mod. */
class HiddenHud1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Overlay {
        @SubscribeEvent
        public void text(RenderGameOverlayEvent.Text event) {}
    }

    @Test
    void aHiddenHudPostsNoOverlayEvent() throws Exception {
        var overlay = new Overlay();
        MinecraftForge.EVENT_BUS.register(overlay);
        try (var game = new RunningGame()) {
            assertTrue(HudEvents1710.wants(RenderGameOverlayEvent.Text.class));
            game.hud(false);
            assertFalse(HudEvents1710.wants(RenderGameOverlayEvent.Text.class));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(overlay);
        }
    }
}
