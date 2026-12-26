package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** {@code Matrix4f.orthographic(width, height, near, far)} of 1.14.4 to 1.16.5: rows (2/w, 0, 0, -1), (0, 2/h, 0, -1), (0, 0, -2/(far - near), ...). */
class Orthographic1165Test {
    @Test
    void theOriginIsTheLowerLeftCorner() {
        var m = ClientCalls1165.orthographic(200, -100, 1000, 3000);
        assertEquals(0.01F, m.m00());
        assertEquals(-0.02F, m.m11());
        assertEquals(-0.001F, m.m22());
        assertEquals(-1.0F, m.m30());
        assertEquals(-1.0F, m.m31());
        assertEquals(-2.0F, m.m32());
        assertEquals(1.0F, m.m33());
    }
}
