package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped.ArmPose;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import org.junit.jupiter.api.Test;

class Client189Test {
    @Test
    void aBoxHasTwelveEdgesOfItsOwnLength() {
        double[][] p = Client189.edges(new AxisAlignedBB(0, 0, 0, 1, 2, 4));
        assertEquals(24, p.length);
        Set<String> seen = new HashSet<>();
        double total = 0;
        for (int i = 0; i < p.length; i += 2) {
            seen.add(java.util.Arrays.toString(p[i]) + java.util.Arrays.toString(p[i + 1]));
            total += Math.abs(p[i][0] - p[i + 1][0]) + Math.abs(p[i][1] - p[i + 1][1]) + Math.abs(p[i][2] - p[i + 1][2]);
        }
        assertEquals(12, seen.size());
        assertEquals(4 * (1 + 2 + 4), total);
        assertArrayEquals(new double[] {0, 0, 0}, p[0]);
    }

    /** 1.8 set the held item number for every entity and the bow flag after it. */
    @Test
    void theArmNumbersAreThePoses() {
        assertEquals(0, Client189.held(ArmPose.EMPTY));
        assertEquals(1, Client189.held(ArmPose.ITEM));
        assertEquals(1, Client189.held(ArmPose.BOW_AND_ARROW));
        assertEquals(3, Client189.held(ArmPose.BLOCK));
        for (int held : new int[] {0, 1, 3}) assertEquals(held, Client189.held(Client189.pose(ArmPose.EMPTY, held)));
        assertEquals(ArmPose.BOW_AND_ARROW, Client189.pose(ArmPose.BOW_AND_ARROW, 1));
        assertEquals(ArmPose.EMPTY, Client189.pose(ArmPose.BOW_AND_ARROW, 0));
    }
}
