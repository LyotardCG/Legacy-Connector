package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Level event 2006 of 1.7.10: 150 grains per unit of force, which grows by a fifteenth per block fallen, up to 2.5. */
class LandingDust1710Test {
    @Test
    void theForceOfALanding() {
        assertEquals(0.2, LevelEvents1710.landingForce(0), 1e-6);
        assertEquals(1.2, LevelEvents1710.landingForce(15), 1e-6);
        assertEquals(10.0, LevelEvents1710.landingForce(1000), 1e-6);
    }
}
