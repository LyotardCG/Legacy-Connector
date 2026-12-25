package org.kylepitcock.legacyconnector.client.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.EventBus;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.core.event.ReflectiveEventBus;

/** Legacy HUDs have their place before they are on the screen. */
class HudLayoutTest {
    private static final int W = 480, H = 270;

    public static final class Handler {
        @SubscribeEvent
        public void onOverlay(RenderGameOverlayEvent.Post event) {}
    }

    @Test
    void aHandlerIsKnownBeforeItsEventIsPosted() {
        EventBus bus = new EventBus();
        bus.register(new Handler());
        String name = Handler.class.getName() + ".onOverlay";
        assertTrue(ReflectiveEventBus.handlers(HudLayout.INSTANCE::covers).stream().anyMatch(h -> h.name().equals(name)));
        assertTrue(HudLayout.unseen().stream().anyMatch(s -> s.endsWith("HudLayoutTest$Handler.onOverlay")), () -> HudLayout.unseen().toString());
    }

    @Test
    void shapesKeepTheirAnchorAtAnotherSize() {
        List<int[]> at = HudLayout.anchored(List.of(new int[] {2, 2, 40, 10}, new int[] {W - 42, H - 12, 40, 10}, new int[] {W / 2 - 20, 4, 40, 10}),
                W, H, 640, 360);
        assertArrayEquals(new int[] {2, 2, 40, 10}, at.get(0));
        assertArrayEquals(new int[] {598, 348, 40, 10}, at.get(1));
        assertArrayEquals(new int[] {300, 4, 40, 10}, at.get(2));
    }

    @Test
    void aPlaceInACornerStaysThereThroughAWindow() {
        // drawn at the right edge's middle, dragged to the bottom left corner
        int[] saved = {-(W - 42), H - (H / 2 - 30) - 52, W, H, W - 42, H / 2 - 30, 40, 52};
        for (int[] size : new int[][] {{W, H}, {427, 240}, {960, 540}, {W, H}}) {
            int[] move = HudLayout.offsetAt(saved, size[0], size[1]);
            assertEquals(2 - 2, size[0] - 42 + move[0], "x at " + size[0]);
            assertEquals(size[1] - 52, size[1] / 2 - 30 + move[1], "y at " + size[1]);
        }
        assertArrayEquals(new int[] {5, -7}, HudLayout.offsetAt(new int[] {5, -7}, 960, 540)); // a file of an older version
    }

    @Test
    void shapesSurviveTheFile() {
        var read = HudLayout.readShapes(HudLayout.writeShapes(Map.of("a.B.c#ALL", new HudLayout.Remembered(W, H, List.of(new int[] {1, 2, 30, 4})))));
        assertEquals(1, read.size());
        assertEquals(W, read.get("a.B.c#ALL").w());
        assertArrayEquals(new int[] {1, 2, 30, 4}, read.get("a.B.c#ALL").pieces().get(0));
        assertTrue(HudLayout.readShapes("{\"x\": 3, \"y\": [480, 270], \"z\": [480, 270, [1, 2]]}").isEmpty());
    }

    @Test
    void aHiddenOverlayIsPlacedBeforeItAppearsAndStaysThere() {
        var shown = HudLayout.overlay("zz.first.Hud.draw", "ALL", null);
        var hidden = HudLayout.overlay("aa.second.Hud.draw", "ALL", null); // sorts first: order of appearance decides, not the key
        List<int[]> corner = List.of(new int[] {2, 2, 60, 20});
        HudLayout.drawn(shown, corner);
        shown.since = 1;
        hidden.last = corner;
        hidden.lastW = W;
        hidden.lastH = H;

        HudLayout.layout(System.currentTimeMillis(), W, H, List.of());
        assertEquals(0, shown.dx | shown.dy, "what is on the screen stays");
        int dx = hidden.dx, dy = hidden.dy;
        assertNotEquals(0, dx | dy, "the hidden one has a free place already");

        HudLayout.drawn(hidden, corner);
        hidden.since = 2;
        HudLayout.layout(System.currentTimeMillis(), W, H, List.of());
        assertEquals(0, shown.dx | shown.dy);
        assertEquals(dx, hidden.dx);
        assertEquals(dy, hidden.dy);
    }
}
