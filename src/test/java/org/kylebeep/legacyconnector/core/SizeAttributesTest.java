package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A size goes to the clients as a factor of the entity's own size: they must get exactly the size the mod wrote, not one a rounding step away. */
class SizeAttributesTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aClientGetsExactlyTheSizeTheModWrote() {
        for (float base : new float[] {0.6F, 1.8F, 1.62F, 0.7F, 1.95F, 2.04F}) {
            for (float size = 0.05F; size < 40.0F; size += 0.0137F) {
                double sent = SizeAttributes.factor(size, base) - 1.0; // the modifier's amount; the attribute's base value is 1
                assertEquals(size == base ? 0.0F : size, SizeAttributes.size(1.0 * (1.0 + sent), base), 0.0F, size + " of " + base);
            }
        }
    }

    @Test
    void anUnsetSizeChangesNothing() {
        assertEquals(1.0, SizeAttributes.factor(0.0F, 1.8F));
        assertEquals(0.0F, SizeAttributes.size(1.0, 1.8F));
    }
}
