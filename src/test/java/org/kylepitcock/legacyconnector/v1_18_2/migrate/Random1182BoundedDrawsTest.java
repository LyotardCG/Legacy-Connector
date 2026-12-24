package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** The java.util.Random draws 1.18.2's WorldgenRandom inherited: in range, and drawn from the source's own state (the same seed gives the same values). */
class Random1182BoundedDrawsTest {
    @Test
    void boundedDrawsStayInRangeAndFollowTheSource() {
        RandomSource a = RandomSource.create(42L);
        RandomSource b = RandomSource.create(42L);
        for (int i = 0; i < 200; i++) {
            double d = Random1182.nextDouble(a, 3.5);
            assertTrue(d >= 0 && d < 3.5, "nextDouble(bound): " + d);
            assertEquals(d, Random1182.nextDouble(b, 3.5));
            float f = Random1182.nextFloat(a, -2f, 2f);
            assertTrue(f >= -2f && f < 2f, "nextFloat(origin, bound): " + f);
            assertEquals(f, Random1182.nextFloat(b, -2f, 2f));
            long l = Random1182.nextLong(a, 10L, 20L);
            assertTrue(l >= 10L && l < 20L, "nextLong(origin, bound): " + l);
            assertEquals(l, Random1182.nextLong(b, 10L, 20L));
        }
        // the draws advanced the source itself
        assertEquals(a.nextLong(), b.nextLong());
    }
}
