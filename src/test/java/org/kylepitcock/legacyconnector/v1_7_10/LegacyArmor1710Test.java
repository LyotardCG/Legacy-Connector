package org.kylepitcock.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.LegacyArmor1710;

class LegacyArmor1710Test {
    /** Forge 1.7.10: 4% per armor point, 25 points stop everything. */
    @Test
    void flatFourPercentPerPoint() {
        int[][] table = {
                // points, damage, expected (damage * (25 - points) / 25)
                {0, 350, 350}, {1, 25, 24}, {10, 100, 60}, {20, 350, 70}, {24, 350, 14}, {25, 350, 0}, {42, 350, 0}, {42, 225, 0},
        };
        for (int[] row : table) assertEquals(row[2], LegacyArmor1710.afterPoints(row[1], row[0]), 1e-4, row[0] + " points, " + row[1] + " damage");
    }
}
