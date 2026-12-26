package org.kylebeep.legacyconnector.v1_13_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Draw1144;

/** 1.13.2 drew the end of the world from the view entity's feet. */
class RenderWorldLast1132Test {
    @Test
    void aPlaceGivenFromTheFeetIsSeenWhereTheCameraSeesIt() {
        Matrix4f rotation = new Matrix4f().rotateX(0.5F).rotateY(2.0F);
        Vec3 feet = new Vec3(1000.25, 64, -300.5);
        // first person, and three blocks behind the player
        for (Vec3 camera : new Vec3[] {feet.add(0, 1.62, 0), feet.add(1.5, 2.4, -2.5)}) {
            Vec3 block = new Vec3(1004, 65, -297), fromCamera = block.subtract(camera), fromFeet = block.subtract(feet);
            Vector3f seen = rotation.transformPosition(fromCamera.toVector3f());
            Vector3f drawn = RenderWorldLast1132.fromFeet(rotation, camera, feet).transformPosition(fromFeet.toVector3f());
            assertTrue(drawn.distance(seen) < 1.0E-3, drawn + " " + seen);
        }
    }

    /** {@code staticPlayerX}, the entity dispatcher's and the particles' position are the same place while the handlers run. */
    @Test
    void theStaticPositionsAnswerTheFeet() {
        double[] seen = new double[4];
        Draw1144.seenFrom(new Vec3(1, 2, 3), () -> {
            seen[0] = Draw1144.xOff();
            Draw1144.setYOff(9);
            seen[1] = Draw1144.yOff();
            seen[2] = Draw1144.cameraZ();
            Draw1144.seenFrom(new Vec3(5, 5, 5), () -> { });
            seen[3] = Draw1144.cameraX();
        });
        assertEquals(1, seen[0]);
        assertEquals(9, seen[1], "a value the mod set");
        assertEquals(3, seen[2]);
        assertEquals(1, seen[3]);
    }
}
