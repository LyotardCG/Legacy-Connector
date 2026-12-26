package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** The arguments of a mod's copy of a game enum, fitted to the layer's constructor. */
class EditedEnumsRuntimeTest {
    enum Material {
        CLOTH(5, 1.0F);

        final int factor;
        final float speed;

        Material(int factor, float speed) {
            this.factor = factor;
            this.speed = speed;
        }
    }

    @Test
    void wholeNumbersFitAFloatParameter() {
        assertArrayEquals(new Object[] {17, 4}, EditedEnums.fit(Material.class, new Object[] {17, 4}));
    }

    @Test
    void theNameAndNumberOfDecompiledSourcesAreLeftOut() {
        assertArrayEquals(new Object[] {17, 4.0F}, EditedEnums.fit(Material.class, new Object[] {"RED", 1, 17, 4.0F}));
    }

    @Test
    void anotherShapeIsRefused() {
        assertNull(EditedEnums.fit(Material.class, new Object[] {"RED"}));
    }

    @Test
    void twoModsConstantsOfOneNameStayApart() {
        Material first = (Material) EditedEnums.add(Material.class, "BLUE", new Object[] {17, 4});
        Material second = (Material) EditedEnums.add(Material.class, "BLUE", new Object[] {33, 2.0F});
        assertEquals(17, first.factor);
        assertEquals(4.0F, first.speed);
        assertEquals(33, second.factor);
        assertEquals("BLUE_2", second.name());
        assertEquals(first.ordinal() + 1, second.ordinal());
    }
}
