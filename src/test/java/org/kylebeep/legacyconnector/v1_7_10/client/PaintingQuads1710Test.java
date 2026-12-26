package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The old painting renderer's geometry: size, and the picture's place on the sheet. */
class PaintingQuads1710Test {
    @Test void aWidePaintingIsTwoBoxesWithItsPictureInFront() {
        List<double[]> all = new ArrayList<>();
        PaintingQuads.emit(32, 16, 64, 32, (x, y, z, u, v, nx, ny, nz) -> all.add(new double[] {x, y, z, u, v, nz}));
        assertEquals(2 * 6 * 4, all.size());
        var front = all.stream().filter(q -> q[5] == -1).toList();
        assertEquals(8, front.size());
        for (double[] q : front) {
            // the front is seen from -z: the picture's left edge is at +x, its top edge up
            assertEquals((64 + 16 - q[0]) / 256.0, q[3], 1e-6);
            assertEquals((32 + 8 - q[1]) / 256.0, q[4], 1e-6);
            assertEquals(-0.5, q[2]);
        }
        assertEquals(16, all.stream().mapToDouble(q -> q[0]).max().orElseThrow());
        assertEquals(-8, all.stream().mapToDouble(q -> q[1]).min().orElseThrow());
    }
}
