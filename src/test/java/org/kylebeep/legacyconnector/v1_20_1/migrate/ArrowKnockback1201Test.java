package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Which knockback counts at a hit: the number a mod set, what an arrow's own setKnockback passes on, or the weapon's. */
class ArrowKnockback1201Test {
    static class Plain {}

    /** Takes no Punch. */
    static class Heavy {
        int asked;

        public void setKnockback(int knockback) {
            asked = knockback;
        }
    }

    /** Adds one of its own. */
    static class Strong {
        public void setKnockback(int knockback) {
            ArrowKnockback1201.store(this, knockback + 1);
        }
    }

    @Test
    void theWeaponsWhenNothingWasSet() {
        assertEquals(2.0, ArrowKnockback1201.atHit(new Plain(), 2.0));
    }

    @Test
    void theNumberAModSetReplacesTheWeapons() {
        Plain arrow = new Plain();
        ArrowKnockback1201.set(arrow, 3);
        assertEquals(3.0, ArrowKnockback1201.atHit(arrow, 2.0));
        ArrowKnockback1201.set(arrow, 0);
        assertEquals(0.0, ArrowKnockback1201.atHit(arrow, 2.0));
        assertEquals(2.0, ArrowKnockback1201.atHit(new Plain(), 2.0), "another arrow");
    }

    @Test
    void anArrowsOwnSetterDecides() {
        Heavy heavy = new Heavy();
        ArrowKnockback1201.set(heavy, 2);
        assertEquals(2, heavy.asked);
        assertEquals(0.0, ArrowKnockback1201.atHit(heavy, 2.0));
        Strong strong = new Strong();
        ArrowKnockback1201.set(strong, 2);
        assertEquals(3.0, ArrowKnockback1201.atHit(strong, 2.0));
    }
}
