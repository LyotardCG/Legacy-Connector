package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.InventoryPreview1201.Box;
import org.kylebeep.legacyconnector.v1_20_1.migrate.InventoryPreview1201.Drawn;

/** What a hook changed in 1.20.1's draw of the inventory's player, on 1.21.1's box. */
class InventoryPreview1201Test {
    private static final Box BOX = new Box(26, 8, 75, 78, 30, 100.0F, 60.0F);
    private static final Drawn BEFORE = new Drawn(51, 75, 30, -49.0F, -35.0F, null);

    private static Box moved(int x, int y, int scale, float angleX, float angleY) {
        return InventoryPreview1201.move(BOX, BEFORE, new Drawn(x, y, scale, angleX, angleY, null), 0.0625F, 1.8F, 1.0F);
    }

    @Test
    void theBoxAndTheMouseMoveTogether() {
        assertEquals(BOX, moved(51, 75, 30, -49.0F, -35.0F));
        assertEquals(new Box(36, 8, 85, 78, 30, 110.0F, 60.0F), moved(61, 75, 30, -49.0F, -35.0F));
        assertEquals(new Box(26, 5, 75, 75, 30, 100.0F, 57.0F), moved(51, 72, 30, -49.0F, -35.0F));
    }

    @Test
    void anotherAngleOnlyMovesTheMouse() {
        assertEquals(new Box(26, 8, 75, 78, 30, 95.0F, 60.0F), moved(51, 75, 30, -44.0F, -35.0F));
    }

    @Test
    void aLargerModelKeepsItsFeet() {
        Box b = moved(51, 75, 40, -49.0F, -35.0F);
        assertEquals(40, b.scale());
        float before = (BOX.y1() + BOX.y2()) / 2.0F + 30 * (0.9F + 0.0625F), after = (b.y1() + b.y2()) / 2.0F + 40 * (0.9F + 0.0625F);
        assertEquals(before, after, 0.51F);
    }
}
