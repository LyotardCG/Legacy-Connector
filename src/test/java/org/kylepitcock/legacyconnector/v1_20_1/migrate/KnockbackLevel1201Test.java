package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** A legacy getKnockbackBonus handler sees the level and changes 1.21.1's knockback strength by what it added, keeping the attribute's fraction. */
class KnockbackLevel1201Test {
    @Test
    void levelIsTheWholePartAndAChangeIsAddedToTheStrength() {
        assertEquals(1, MixinTargetCompat.knockbackLevel(1.5f));
        assertEquals(3.5f, MixinTargetCompat.knockbackWithLevel(3, 1.5f));
        assertEquals(1.5f, MixinTargetCompat.knockbackWithLevel(1, 1.5f));
        assertEquals(0, MixinTargetCompat.knockbackLevel(0.0f));
    }
}
