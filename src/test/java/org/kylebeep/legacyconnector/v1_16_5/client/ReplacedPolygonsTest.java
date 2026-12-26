package org.kylebeep.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A cube whose faces a mod replaced (a Blockbench model's own texture coordinates) is told from one as its constructor made it. */
class ReplacedPolygonsTest {
    @Test
    void replacedFacesAreSeen() {
        Object a = new Object(), b = new Object();
        Object[] now = {a, b};
        Object[] made = now.clone();
        assertFalse(ReplacedPolygons.replaced(made, now));
        assertTrue(ReplacedPolygons.replaced(made, new Object[] {a, new Object()}));
        assertTrue(ReplacedPolygons.replaced(made, new Object[] {a}));
        now[1] = new Object();
        assertTrue(ReplacedPolygons.replaced(made, now), "one face replaced in the same array");
        assertFalse(ReplacedPolygons.replaced(null, now));
    }
}
