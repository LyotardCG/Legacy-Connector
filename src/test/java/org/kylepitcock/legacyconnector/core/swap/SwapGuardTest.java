package org.kylepitcock.legacyconnector.core.swap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SwapGuardTest {
    @Test
    void withoutASwapNothingIsMarked() {
        if (ClassSwaps.ACTIVE) return; // a developer run with a coremod list: the guard is live then
        Object player = new Object();
        try (var scope = SwapGuard.forward(player, SwapSlot.MOVE)) {
            assertFalse(SwapGuard.inside(player, SwapSlot.MOVE));
        }
    }

    @Test
    void slotsNameTheLegacyAndModernMethod() {
        assertTrue(SwapSlot.DISMOUNT.legacy.equals("dismountRidingEntity") && SwapSlot.DISMOUNT.modern.equals("stopRiding"));
        assertTrue(SwapSlot.RIDE.legacy.equals("updateRidden") && SwapSlot.RIDE.modern.equals("rideTick"));
    }

    @Test
    void bedDegreesMapBackToTheNearestDirection() {
        assertTrue(PlayerSwapRuntime.bedDirection(0.0F) == net.minecraft.core.Direction.WEST);
        assertTrue(PlayerSwapRuntime.bedDirection(90.0F) == net.minecraft.core.Direction.SOUTH);
        assertTrue(PlayerSwapRuntime.bedDirection(180.0F) == net.minecraft.core.Direction.EAST);
        assertTrue(PlayerSwapRuntime.bedDirection(270.0F) == net.minecraft.core.Direction.NORTH);
        assertTrue(PlayerSwapRuntime.bedDirection(-90.0F) == net.minecraft.core.Direction.NORTH);
        assertTrue(PlayerSwapRuntime.bedDirection(100.0F) == net.minecraft.core.Direction.SOUTH);
    }

    @Test
    void pendingArgumentsAreOnlyVisibleToTheDispatchedEntityAndSlot() {
        assertTrue(PlayerSwapRuntime.pending(new Object(), SwapSlot.PORTAL) == null);
    }
}
