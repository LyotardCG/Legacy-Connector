package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Where a legacy armor part is drawn sideways: the order is head, body, right arm, left arm, right leg, left leg. */
class LegacyArmorPoseTest {
    @Test
    void aPartAtItsUsualPlaceTakesTheWearersPlace() {
        assertEquals(1.9F, LegacyArmorPose.sideways(5, 1.9F, 1.9F), 1e-6F);
        assertEquals(-2.0F, LegacyArmorPose.sideways(4, -2.0F, -1.9F), 1e-6F, "a skeleton's legs are further apart");
        assertEquals(0.0F, LegacyArmorPose.sideways(1, 0.0F, 0.0F), 1e-6F);
    }

    @Test
    void aLegAnchorInTheMiddleStaysThere() {
        assertEquals(0.0F, LegacyArmorPose.sideways(5, 1.9F, 0.0F), 1e-6F);
        assertEquals(0.0F, LegacyArmorPose.sideways(4, -1.9F, 0.0F), 1e-6F);
    }

    @Test
    void aPlaceCopiedFromTheWearerIsNotAddedAgain() {
        assertEquals(3.5F, LegacyArmorPose.sideways(1, 3.5F, 3.5F), 1e-6F, "an animation moved the body and the armor model copied it");
    }

    @Test
    void armsAreAlwaysPlacedByThePose() {
        assertEquals(-5.0F, LegacyArmorPose.sideways(2, -5.0F, 5.0F), 1e-6F, "the legacy pose overwrote the arms' place, too");
    }

    @Test
    void onlyAPartWithNothingOfItsOwnIsAtTheOrigin() {
        assertTrue(LegacyArmorPose.atOrigin(0, 0, 0, 0, 0, 0));
        assertTrue(LegacyArmorPose.atOrigin(-0.0F, 0, 0, 0, 0, 0));
        assertFalse(LegacyArmorPose.atOrigin(0, 0, 0, 0, 0.1F, 0), "a turned part");
        assertFalse(LegacyArmorPose.atOrigin(0, 12, 0, 0, 0, 0), "a moved part");
    }

    @Test
    void anOffsetOfManyBlocksHidesAPart() {
        assertTrue(LegacyArmorPose.outOfSight(0, 256, 0));
        assertTrue(LegacyArmorPose.outOfSight(0, -256, 0));
        assertFalse(LegacyArmorPose.outOfSight(0, 1.5F, -2), "an animation's offset");
    }
}
