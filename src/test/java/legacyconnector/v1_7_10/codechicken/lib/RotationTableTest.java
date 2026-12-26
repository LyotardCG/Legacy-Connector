package legacyconnector.v1_7_10.codechicken.lib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.codechicken.lib.vec.Quat;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rotation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Transformation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import org.junit.jupiter.api.Test;

/** The tables parts on the faces of a block are turned with. */
class RotationTableTest {
    private static boolean same(Vector3 a, Vector3 b) {
        return a.copy().subtract(b).mag() < 1e-6;
    }

    @Test
    void aSideRotationBringsTheBottomToThatSide() {
        for (int s = 0; s < 6; s++) {
            Vector3 down = Rotation.axes[0].copy();
            Rotation.sideRotations[s].apply(down);
            assertTrue(same(down, Rotation.axes[s]), "side " + s + ": " + down);
        }
    }

    @Test
    void rotateSideAgreesWithTheOrientation() {
        for (int s = 0; s < 6; s++) {
            for (int r = 0; r < 4; r++) {
                int turned = Rotation.rotateSide(s, r);
                assertEquals(r, Rotation.rotationTo(s, turned), s + "/" + r);
                Transformation t = Rotation.sideOrientation(s, r);
                Vector3 front = Rotation.axes[3].copy();
                t.apply(front);
                assertTrue(same(front, Rotation.axes[turned]), "side " + s + " rotation " + r + ": " + front + " but " + Rotation.axes[turned]);
            }
        }
    }

    @Test
    void aQuaternionTurnsAsTheRotationDoes() {
        Vector3 a = new Vector3(1, 2, 3), b = a.copy();
        new Rotation(0.7, 0, 1, 0).apply(a);
        Quat.aroundAxis(0, 1, 0, 0.7).rotate(b);
        assertEquals(a.x, b.x, 1e-9);
        assertEquals(a.y, b.y, 1e-9);
        assertEquals(a.z, b.z, 1e-9);
    }
}
