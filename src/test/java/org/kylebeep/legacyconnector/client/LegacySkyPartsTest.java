package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The sky meshes against values worked out apart from the code, from 1.12.2's {@code RenderGlobal.renderSky(BufferBuilder, float, boolean)} and {@code renderStars}. */
class LegacySkyPartsTest {
    private final List<double[]> got = new ArrayList<>();

    @Test
    void theUpperPlaneIsSeenFromBelow() {
        LegacySkyParts.plane(16.0F, false, (x, y, z) -> got.add(new double[] {x, y, z}));
        assertEquals(13 * 13 * 4, got.size());
        assertArrayEquals(new double[] {-384, 16, -384}, got.get(0));
        assertArrayEquals(new double[] {-320, 16, -384}, got.get(1));
        assertArrayEquals(new double[] {-320, 16, -320}, got.get(2));
        assertArrayEquals(new double[] {384, 16, 448}, got.get(got.size() - 1));
    }

    @Test
    void theLowerPlaneIsSeenFromAbove() {
        LegacySkyParts.plane(-16.0F, true, (x, y, z) -> got.add(new double[] {x, y, z}));
        assertEquals(13 * 13 * 4, got.size());
        assertArrayEquals(new double[] {-320, -16, -384}, got.get(0));
        assertArrayEquals(new double[] {-384, -16, -384}, got.get(1));
    }

    @Test
    void theStarsAreTheOriginals() {
        LegacySkyParts.stars((x, y, z) -> got.add(new double[] {x, y, z}));
        assertEquals(780 * 4, got.size());
        assertArrayEquals(new double[] {-53.42527643392977, 69.84777225290135, 47.61379694886983}, got.get(0), 1.0E-9);
        assertArrayEquals(new double[] {-53.06845677969113, 70.00370777262579, 47.783521257124406}, got.get(2), 1.0E-9);
        assertArrayEquals(new double[] {-19.4096891073779, 92.14289481921426, -33.66044943249118}, got.get(got.size() - 1), 1.0E-9);
    }
}
