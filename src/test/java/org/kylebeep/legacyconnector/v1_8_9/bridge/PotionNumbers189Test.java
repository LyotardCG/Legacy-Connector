package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a 1.8.9 mod reads as a potion's metadata and effects. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class PotionNumbers189Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void aPotionKeepsItsNumber() {
        for (int number : new int[] {8193, 8225, 8257, 8194, 8195, 8259, 8196, 8197, 8229, 8198, 8200, 8264, 8201, 8233, 8202, 8203, 8235, 8204, 8236, 8205, 8206, 8192, 16,
                16385, 16417, 16449, 16386, 16387, 16388, 16420, 16389, 16421, 16390, 16392, 16393, 16394, 16395, 16396, 16428, 16397, 16398, 16384}) {
            assertEquals(number, Redirects189.itemMeta(new ItemStack(Items.POTIONITEM, 1, number)));
        }
    }

    /** From 1.8.9's PotionHelper: 3600 ticks, 9600 for the long form, half with tier II, by the kind's share, a quarter less when thrown. */
    @Test
    void theEffects() {
        int[][] rows = {{8193, 900, 0}, {8257, 2400, 0}, {8225, 450, 1}, {8289, 1200, 1}, {8260, 2400, 0}, {8228, 450, 1}, {8227, 3600, 0}, {8264, 4800, 0},
                {8232, 1800, 0}, {8235, 1800, 1}, {8229, 1, 1}, {16386, 2701, 0}, {16388, 676, 0}, {16389, 1, 0}};
        for (int[] row : rows) {
            var effect = Redirects189.potionEffects(row[0], false).get(0);
            assertEquals(row[1], effect.getDuration(), "" + row[0]);
            assertEquals(row[2], effect.getAmplifier(), "" + row[0]);
        }
        assertNull(Redirects189.potionEffects(8192, false));
        assertNull(Redirects189.potionEffects(16, false));
    }
}
