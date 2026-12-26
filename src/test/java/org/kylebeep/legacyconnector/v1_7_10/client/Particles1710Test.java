package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** The ids in 1.7.10's cracking particle names. */
class Particles1710Test {
    @Test
    void readsIdAndDamage() {
        assertArrayEquals(new int[] {263, 1}, Particles1710.ids("iconcrack_263_1"));
        assertArrayEquals(new int[] {35, 14}, Particles1710.ids("blockcrack_35_14"));
        assertArrayEquals(new int[] {1, 0}, Particles1710.ids("blockdust_1_0"));
    }

    @Test
    void damageIsOptional() {
        assertArrayEquals(new int[] {344, 0}, Particles1710.ids("iconcrack_344"));
    }

    @Test
    void otherNamesHaveNone() {
        assertNull(Particles1710.ids("flame"));
        assertNull(Particles1710.ids("iconcrack_"));
        assertNull(Particles1710.ids("blockcrack_stone_0"));
    }
}
