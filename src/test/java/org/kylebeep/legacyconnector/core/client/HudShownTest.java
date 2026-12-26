package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Consumer;
import net.minecraft.client.gui.screens.ChatScreen;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.RunningGame;

/** F1 without a screen: no overlay of an old mod is drawn and none of its HUD listeners runs; with a screen open the HUD is there in spite of it. */
class HudShownTest {
    private RunningGame game;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void start() throws Exception {
        game = new RunningGame();
    }

    @AfterEach
    void stop() throws Exception {
        game.close();
    }

    @Test
    void onlyF1WithoutAScreenHidesIt() throws Exception {
        assertTrue(HudShown.now());
        game.hud(false);
        assertFalse(HudShown.now());
        game.minecraft.screen = Allocated.of(ChatScreen.class);
        assertTrue(HudShown.now());
        game.close();
        assertTrue(HudShown.now(), "no game yet");
    }

    @Test
    void anOldModsListenersOfTheGamesOwnEventsWait() throws Exception {
        var bus = BusBuilder.builder().build();
        int[] runs = new int[1];
        Consumer<RenderGuiLayerEvent.Post> layer = e -> runs[0]++;
        Consumer<RenderGuiEvent.Post> whole = e -> runs[0]++;
        legacyconnector.v1_20_1.ForgeApi1201.addListenerSafe(bus, EventPriority.NORMAL, false, RenderGuiLayerEvent.Post.class, layer);
        legacyconnector.v1_20_1.ForgeApi1201.addListenerSafe(bus, EventPriority.NORMAL, false, RenderGuiEvent.Post.class, whole);
        bus.post(Allocated.of(RenderGuiLayerEvent.Post.class));
        bus.post(Allocated.of(RenderGuiEvent.Post.class));
        assertEquals(2, runs[0]);
        game.hud(false);
        bus.post(Allocated.of(RenderGuiLayerEvent.Post.class));
        bus.post(Allocated.of(RenderGuiEvent.Post.class));
        assertEquals(2, runs[0]);
        assertFalse(HudShown.isHudEvent(ScreenEvent.Render.Post.class));
    }

    public static class Handler {
        int runs;

        @net.neoforged.bus.api.SubscribeEvent
        public void layer(RenderGuiLayerEvent.Post event) {
            runs++;
        }
    }

    /** An object registered while the game runs, when no mod is being loaded; unregistering it ends the wrapped handler too. */
    @Test
    void anOldModsHandlerObjectWaitsToo() throws Exception {
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.start();
        var handler = new Handler();
        legacyconnector.v1_20_1.ForgeApi1201.busRegister(bus, handler);
        try {
            bus.post(Allocated.of(RenderGuiLayerEvent.Post.class));
            game.hud(false);
            bus.post(Allocated.of(RenderGuiLayerEvent.Post.class));
            assertEquals(1, handler.runs);
        } finally {
            legacyconnector.v1_20_1.ForgeApi1201.busUnregister(bus, handler);
        }
        game.hud(true);
        bus.post(Allocated.of(RenderGuiLayerEvent.Post.class));
        assertEquals(1, handler.runs);
    }
}
