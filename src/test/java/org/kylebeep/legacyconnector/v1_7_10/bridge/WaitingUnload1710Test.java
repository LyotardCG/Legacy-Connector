package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import java.util.UUID;
import legacyconnector.v1_7_10.net.minecraftforge.common.DimensionManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A request to unload a world waits for the players inside, but not for one who enters after it. */
class WaitingUnload1710Test {
    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void whoLeavesDoesNotEndTheRequest() {
        assertFalse(DimensionManager.mcc$enteredSince(9001, Set.of(A, B)));
        assertFalse(DimensionManager.mcc$enteredSince(9001, Set.of(A)));
        assertFalse(DimensionManager.mcc$enteredSince(9001, Set.of()));
    }

    @Test
    void whoEntersEndsIt() {
        assertFalse(DimensionManager.mcc$enteredSince(9002, Set.of(A, B)));
        assertFalse(DimensionManager.mcc$enteredSince(9002, Set.of(A)));
        assertTrue(DimensionManager.mcc$enteredSince(9002, Set.of(A, B)), "B came back");
        assertFalse(DimensionManager.mcc$enteredSince(9002, Set.of(A, B)), "a new request starts afresh");
    }
}
