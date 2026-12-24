package org.kylepitcock.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The control channel's {@code click} reaches a screen the way the game's mouse handler does: NeoForge's screen mouse events come first (a widget a mod
 * adds through screen events, Polymorph's recipe switch, takes the click there), the screen gets what they leave, and the post event follows it.
 */
class RemoteControlClickTest {
    private static final List<String> SEEN = new ArrayList<>();
    private static volatile boolean takeClick;

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        // the game bus is built stopped and started once mods have loaded; in a test JVM nothing starts it
        NeoForge.EVENT_BUS.start();
        NeoForge.EVENT_BUS.addListener((ScreenEvent.MouseButtonPressed.Pre e) -> {
            if (!(e.getScreen() instanceof Probe)) return;
            SEEN.add("pre " + (int) e.getMouseX() + "," + (int) e.getMouseY());
            if (takeClick) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.MouseButtonPressed.Post e) -> {
            if (e.getScreen() instanceof Probe) SEEN.add("post handled=" + e.wasClickHandled());
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.MouseButtonReleased.Pre e) -> {
            if (e.getScreen() instanceof Probe) SEEN.add("release");
        });
    }

    static final class Probe extends Screen {
        Probe() {
            super(Component.literal("probe"));
        }

        @Override
        public boolean mouseClicked(double x, double y, int button) {
            SEEN.add("screen click");
            return false;
        }

        @Override
        public boolean mouseReleased(double x, double y, int button) {
            SEEN.add("screen release");
            return false;
        }
    }

    @Test
    void aClickTheEventsLeaveReachesTheScreen() {
        SEEN.clear();
        takeClick = false;
        RemoteControl.click(new Probe(), 12, 34, 0);
        assertEquals(List.of("pre 12,34", "screen click", "post handled=false", "release", "screen release"), SEEN);
    }

    @Test
    void aClickAWidgetTakesInThePreEventNeverReachesTheScreen() {
        SEEN.clear();
        takeClick = true;
        RemoteControl.click(new Probe(), 12, 34, 0);
        assertEquals(List.of("pre 12,34", "release", "screen release"), SEEN);
    }
}
