package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.org.lwjgl.input.Mouse;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The per-tick handleInput of a legacy screen, and which mouse event a screen reads while one is dispatched. */
class ScreenTickInputTest {
    /** 1.7.10's screen holds an item renderer, and with it the game object, which asks for the game folder. */
    @BeforeAll
    static void gameFolder(@TempDir Path dir) {
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(dir);
    }

    private final List<String> calls = new ArrayList<>();
    private Object open = "mine";

    private final class Screen1710 extends legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen {
        @Override
        public void handleInput() {
            calls.add("input");
        }

        @Override
        public void updateScreen() {
            calls.add("update");
        }
    }

    private final class Screen1122 extends legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen {
        @Override
        public void handleInput() {
            calls.add("input");
            open = "another";
        }

        @Override
        public void updateScreen() {
            calls.add("update");
        }
    }

    private final class ScreenB173 extends legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.Screen {
        @Override
        public void tickInput() {
            calls.add("input");
        }

        @Override
        public void tick() {
            calls.add("update");
        }
    }

    @Test
    void inputComesBeforeUpdate() {
        new Screen1710().mcc$tick(() -> open);
        new ScreenB173().mcc$tick(() -> open);
        assertEquals(List.of("input", "update", "input", "update"), calls);
    }

    @Test
    void aScreenClosedByItsInputIsNotUpdated() {
        new Screen1122().mcc$tick(() -> open);
        assertEquals(List.of("input"), calls);
    }

    /** A map as mods write it: the drags of a tick scroll it in every frame until the next tick. */
    private static final class MapScreen extends legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen {
        int scroll;

        @Override
        public void handleInput() {
            scroll = 0;
            super.handleInput();
        }
    }

    @Test
    void aDragCountsForOneTick() {
        var map = new MapScreen();
        map.mcc$input.event(() -> map.scroll += 5);
        assertEquals(0, map.scroll, "waits for the tick");
        map.mcc$tick(() -> open);
        assertEquals(5, map.scroll, "drawn until the next tick");
        map.mcc$tick(() -> open);
        assertEquals(0, map.scroll, "and no longer");
    }

    @Test
    void waitingEventsReachAnOverrideWithoutSuperAndPlainScreensGetThemAtOnce() {
        var own = new Screen1710();
        own.mcc$input.event(() -> calls.add("event"));
        own.mcc$tick(() -> open);
        new Clicks().mcc$input.event(() -> calls.add("now"));
        assertEquals(List.of("input", "event", "update", "now"), calls);
    }

    /** Counts what handleMouseInput makes of the events. */
    private final class Clicks extends legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen {
        @Override
        public void mouseClicked(int x, int y, int button) {
            calls.add("press " + button);
        }

        @Override
        public void mouseMovedOrUp(int x, int y, int button) {
            calls.add("release " + button);
        }
    }

    @Test
    void aMovementAfterAClickInTheSameFrameIsNoSecondClick() {
        var screen = new Clicks();
        try {
            screen.mcc$mouseClicked(1, 1, 0);
            screen.mcc$mouseMoved(2, 1);
            screen.mcc$mouseReleased(2, 1, 0);
            screen.mcc$mouseMoved(3, 1);
            assertEquals(List.of("press 0", "release 0"), calls);
            assertEquals(0, Mouse.getEventButton(), "the click stays readable while the frame is drawn");
        } finally {
            Mouse.mcc$frameDrawn();
        }
    }

    @Test
    void aScreenOpenedOverTheGameStartsWithoutOldScrolling() {
        Mouse.mcc$scrolled(3);
        Mouse.mcc$resetMotion();
        assertEquals(0, Mouse.getDWheel());
    }
}
