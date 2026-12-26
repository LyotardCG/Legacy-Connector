package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

class ViewGuardTest {
    @Test
    void anOrdinaryProjectionIsUsable() {
        assertTrue(ViewGuard.usable(new Matrix4f().perspective((float) Math.toRadians(70), 16F / 9F, 0.05F, 1024F)));
        assertTrue(ViewGuard.usable(new Matrix4f().perspective((float) Math.toRadians(1), 4F, 0.05F, 8192F)));
    }

    @Test
    void whatDrawsNothingIsNot() {
        assertFalse(ViewGuard.usable(null));
        assertFalse(ViewGuard.usable(new Matrix4f().zero()));
        assertFalse(ViewGuard.usable(new Matrix4f().perspective(Float.NaN, 1F, 0.05F, 1024F)));
        assertFalse(ViewGuard.usable(new Matrix4f().perspective(0F, 1F, 0.05F, 1024F)));
        assertFalse(ViewGuard.usable(new Matrix4f().perspective(1F, 0F, 0.05F, 1024F)));
        assertFalse(ViewGuard.usable(new Matrix4f().perspective(1F, Float.NaN, 0.05F, 1024F)));
    }

    @Test
    void theAngleHasToOpenTheView() {
        assertTrue(ViewGuard.usableFov(70));
        for (double bad : new double[] {0, -5, 180, Double.NaN, Double.POSITIVE_INFINITY}) assertFalse(ViewGuard.usableFov(bad), String.valueOf(bad));
    }

    @Test
    void theStandInHoldsTheCamerasCubeWithinTheSteps() {
        for (double fov : new double[] {Double.NaN, 0, 30, 110}) {
            Matrix4f own = ViewGuard.own(fov, 70, 854, 480, 256F);
            assertTrue(ViewGuard.usable(own));
            var view = new FrustumIntersection(own);
            int steps = 0;
            for (float z = 0; view.intersectAab(-8, -8, z - 8, 8, 8, z + 8) != FrustumIntersection.INSIDE; z -= 4) assertTrue(++steps < CameraWatch.MAX_STEPS);
        }
    }

    @Test
    void theFrameBeforeTheFirstTickSeesWithTheSetting() {
        int before = ViewGuard.broken();
        org.junit.jupiter.api.Assertions.assertEquals(77.0, ViewGuard.fov(0.0, 77.0, 0F, 0F));
        org.junit.jupiter.api.Assertions.assertEquals(before, ViewGuard.broken());
        org.junit.jupiter.api.Assertions.assertEquals(77.0, ViewGuard.fov(Double.NaN, 77.0, Float.NaN, 1F));
        org.junit.jupiter.api.Assertions.assertEquals(before + 1, ViewGuard.broken());
    }
}
