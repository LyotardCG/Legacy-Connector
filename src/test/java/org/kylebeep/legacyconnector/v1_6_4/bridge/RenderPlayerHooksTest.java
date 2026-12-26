package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import testmod1710.RenderAddOns1710;

/** The order of the player renderer hook API's callbacks and what happens to one that fails. How the players look needs a client. */
class RenderPlayerHooksTest {
    @AfterEach
    void forget() {
        RenderPlayerHooks.unregister("first");
        RenderPlayerHooks.unregister("second");
        RenderAddOns1710.SEEN.clear();
    }

    @Test
    void theLastAddOnComesFirstAndTheRendererLast() {
        RenderPlayerHooks.register("first", RenderAddOns1710.First.class);
        RenderPlayerHooks.register("second", RenderAddOns1710.Second.class);
        var renderer = RenderAddOns1710.renderer();
        assertTrue(RenderPlayerHooks.takes(renderer, RenderPlayerHooks.Step.ROTATE));
        assertFalse(RenderPlayerHooks.takes(renderer, RenderPlayerHooks.Step.DRAW));
        assertFalse(RenderPlayerHooks.takesHand(renderer));
        assertEquals(List.of("made first", "made second", "before", "after"), RenderAddOns1710.SEEN);
        RenderAddOns1710.SEEN.clear();
        RenderPlayerHooks.rotate(renderer, null, 0, 10, 0);
        assertEquals(List.of("second 10.0", "first 20.0", "own 21.0"), RenderAddOns1710.SEEN);
    }

    @Test
    void anAddOnThatFailsIsLeftOut() {
        RenderPlayerHooks.register("second", RenderAddOns1710.Second.class);
        var renderer = RenderAddOns1710.renderer();
        assertTrue(RenderPlayerHooks.drawsPlayers(renderer));
        RenderAddOns1710.SEEN.clear();
        RenderPlayerHooks.name(renderer, null, 0, 0, 0);
        assertEquals(List.of("own name"), RenderAddOns1710.SEEN);
        assertFalse(RenderPlayerHooks.drawsPlayers(renderer), "the game draws the players again");
    }

    @Test
    void specialsOfAnAddOnThatFailsLeaveTheRenderersOwnOnce() {
        RenderPlayerHooks.register("first", RenderAddOns1710.First.class);
        RenderPlayerHooks.register("second", RenderAddOns1710.Second.class);
        var renderer = RenderAddOns1710.renderer();
        RenderPlayerHooks.takes(renderer, RenderPlayerHooks.Step.ROTATE);
        for (float passesOnFirst : new float[] {0, 1}) {
            RenderAddOns1710.SEEN.clear();
            RenderPlayerHooks.renderSpecials(renderer, null, passesOnFirst, () -> RenderAddOns1710.SEEN.add("own specials"));
            assertEquals(List.of("own specials"), RenderAddOns1710.SEEN);
        }
    }

    @Test
    void withoutAddOnsNothingIsAsked() {
        assertFalse(RenderPlayerHooks.drawsPlayers(RenderAddOns1710.renderer()));
    }
}
