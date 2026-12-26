package legacyconnector.v1_7_10.codechicken.lib;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.data.MCDataOutputWrapper;
import legacyconnector.v1_7_10.codechicken.lib.raytracer.ExtendedMOP;
import legacyconnector.v1_7_10.codechicken.lib.raytracer.IndexedCuboid6;
import legacyconnector.v1_7_10.codechicken.lib.raytracer.RayTracer;
import legacyconnector.v1_7_10.codechicken.lib.vec.BlockCoord;
import legacyconnector.v1_7_10.codechicken.lib.vec.Cuboid6;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.util.MovingObjectPosition;
import org.junit.jupiter.api.Test;

/** Hits on the boxes of a multipart block, and the coordinate helpers around them. */
class RayTracerTest {
    /** The boxes of a block are given at their place in the world. */
    @Test
    void theNearestBoxOfABlockIsHit() {
        List<IndexedCuboid6> boxes = List.of(new IndexedCuboid6("far", new Cuboid6(10, 5, 7.5, 11, 6, 8)), new IndexedCuboid6("near", new Cuboid6(10, 5, 7, 11, 6, 7.25)));
        MovingObjectPosition hit = RayTracer.instance().rayTraceCuboids(new Vector3(10.5, 5.5, 4), new Vector3(10.5, 5.5, 9), boxes, new BlockCoord(10, 5, 7), null);
        assertEquals("near", ExtendedMOP.<Object>getData(hit));
        assertEquals(2, hit.sideHit);
        assertEquals(MovingObjectPosition.MovingObjectType.BLOCK, hit.typeOfHit);
        assertArrayEquals(new int[] {10, 5, 7}, new int[] {hit.blockX, hit.blockY, hit.blockZ});
        assertEquals(7, hit.hitVec.zCoord, 1e-9);
        assertEquals(9, ((ExtendedMOP) hit).dist, 1e-9, "the square of the distance");
    }

    @Test
    void aMissIsNull() {
        assertNull(RayTracer.instance().rayTraceCuboid(new Vector3(5, 5, 5), new Vector3(5, 5, 9), new Cuboid6(0, 0, 0, 1, 1, 1)));
    }

    @Test
    void coordinates() throws Exception {
        assertEquals(new BlockCoord(1, 1, 1), new BlockCoord(4, 5, 6).sub(3, 4, 5));
        assertEquals(new Vector3(1, 2, 3), new Vector3(new BlockCoord(1, 2, 3)));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        MCDataOutputWrapper out = new MCDataOutputWrapper(new DataOutputStream(bytes));
        assertSame(out, out.writeCoord(new BlockCoord(1, 2, 3)));
        assertArrayEquals(new byte[] {0, 0, 0, 1, 0, 0, 0, 2, 0, 0, 0, 3}, bytes.toByteArray());
    }
}
