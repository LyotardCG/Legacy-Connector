package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import examplemod.Vehicles1122;
import org.junit.jupiter.api.Test;

/** The hosts let a legacy vehicle place its rider itself, in the hook of its own version (1.8 {@code updateRiderPosition}). */
class CustomRider1122Test {
    @Test
    void theHookOfEachVersionCounts() {
        assertTrue(HookState1122.customRider(Vehicles1122.Easel18.class));
        assertTrue(HookState1122.customRider(Vehicles1122.Vehicle112.class));
        assertFalse(HookState1122.customRider(Vehicles1122.Plain.class));
    }
}
