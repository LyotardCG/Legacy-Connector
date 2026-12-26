package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Matrix3d;
import org.junit.jupiter.api.Test;

class LegacyCameraAnglesTest {
    private static Matrix3d view(Matrix3d m, double roll, double pitch, double yaw) {
        return new Matrix3d().rotateZ(Math.toRadians(roll)).mul(m).rotateX(Math.toRadians(pitch)).rotateY(Math.toRadians(yaw + 180.0));
    }

    private static void assertSameView(Matrix3d expected, float[] a) {
        Matrix3d got = view(new Matrix3d(), a[0], a[1], a[2]);
        double[] e = new double[9], g = new double[9];
        expected.get(e);
        got.get(g);
        for (int i = 0; i < 9; i++) assertEquals(e[i], g[i], 1.0e-4, "element " + i);
    }

    @Test
    void aPureRollOrAYawAtLevelPitchIsJustAdded() {
        float[] roll = LegacyCameraAngles.fold(new Matrix3d().rotateZ(Math.toRadians(12.0)), 0, 0, 40);
        assertEquals(12.0, roll[0], 1.0e-3);
        assertEquals(40.0, roll[2], 1.0e-3);
        float[] yaw = LegacyCameraAngles.fold(new Matrix3d().rotateY(Math.toRadians(5.0)), 0, 0, 40);
        assertEquals(45.0, yaw[2], 1.0e-3);
        assertEquals(0.0, yaw[1], 1.0e-3);
    }

    @Test
    void aTurnInTheHookStaysTheSameViewAtAnyPitch() {
        Matrix3d m = new Matrix3d().rotateZ(Math.toRadians(8.0)).rotateY(Math.toRadians(30.0)).rotateX(Math.toRadians(-4.0));
        for (float pitch : new float[] {-70, -20, 0, 35, 80}) {
            float[] a = LegacyCameraAngles.fold(m, 0, pitch, 123);
            assertSameView(view(m, 0, pitch, 123), a);
        }
    }

    @Test
    void aHookWhileLookingStraightUpOrDownKeepsTheView() {
        for (Matrix3d m : new Matrix3d[] {new Matrix3d().rotateZ(Math.toRadians(10.0)), new Matrix3d().rotateY(Math.toRadians(20.0)).rotateZ(Math.toRadians(5.0))}) {
            for (float pitch : new float[] {-90, 90}) {
                for (float yaw = -180; yaw < 180; yaw += 7) assertSameView(view(m, 0, pitch, yaw), LegacyCameraAngles.fold(m, 0, pitch, yaw));
            }
        }
    }

    @Test
    void theOldSumWasAnotherViewWhenPitched() {
        Matrix3d m = new Matrix3d().rotateY(Math.toRadians(30.0));
        // adding the hook's yaw to the camera's yaw (pitch 60) is not the view the hook made
        Matrix3d summed = view(new Matrix3d(), 0, 60, 30 + 10);
        Matrix3d real = view(m, 0, 60, 10);
        double diff = 0;
        double[] a = new double[9], b = new double[9];
        summed.get(a);
        real.get(b);
        for (int i = 0; i < 9; i++) diff += Math.abs(a[i] - b[i]);
        org.junit.jupiter.api.Assertions.assertTrue(diff > 0.1);
    }
}
