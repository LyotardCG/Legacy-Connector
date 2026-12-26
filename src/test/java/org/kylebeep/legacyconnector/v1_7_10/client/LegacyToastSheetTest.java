package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/** The backgrounds of 1.12.2's toast sheet from the top (compared with the original picture: no pixel differs). */
class LegacyToastSheetTest {
    @Test
    void theThirdRowIsTheSystemToasts() {
        assertArrayEquals(new String[] {"advancement", "recipe", "system", "tutorial"}, LegacyToastSheet.ROWS);
    }
}
