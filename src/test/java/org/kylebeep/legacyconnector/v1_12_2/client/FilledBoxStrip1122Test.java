package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderGlobal;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** {@code addChainedFilledBoxVertices} is one triangle strip: it has to cover each side of the box exactly once. */
class FilledBoxStrip1122Test {
    @Test
    void coversEverySide() throws Exception {
        GameForTests.boot();
        var field = RenderGlobal.class.getDeclaredField("BOX_STRIP");
        field.setAccessible(true);
        int[] strip = (int[]) field.get(null);
        assertEquals(30, strip.length);
        Map<String, Integer> sides = new HashMap<>();
        for (int i = 2; i < strip.length; i++) {
            int a = strip[i - 2], b = strip[i - 1], c = strip[i];
            if (a == b || b == c || a == c) continue;
            int set = a & b & c, clear = ~(a | b | c) & 7;
            assertEquals(1, Integer.bitCount(set) + Integer.bitCount(clear), "triangle " + i + " lies in one side");
            sides.merge(set + "/" + clear, 1, Integer::sum);
        }
        assertEquals(6, sides.size());
        sides.forEach((side, triangles) -> assertEquals(2, triangles, side));
    }
}
