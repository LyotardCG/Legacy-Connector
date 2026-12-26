package org.kylebeep.legacyconnector.v1_9_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_8_9.bridge.Redirects189;
import testmod1122.LightAir1122;

/** What leaves may replace: Forge for 1.8 to 1.9.4 said everything that is not a full block, Forge for 1.10 to 1.12.2 only air and leaves. */
class LeavesRuleTest {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static boolean in1122(Block b) {
        return b.canBeReplacedByLeaves(b.getDefaultState(), null, null);
    }

    private static boolean in194(Block b) {
        return Redirects194.canBeReplacedByLeaves(b, b.getDefaultState(), null, null);
    }

    @Test
    void from110OnOnlyAirAndLeaves() {
        assertEquals(List.of(true, true), List.of(in1122(Blocks.AIR), in1122(Blocks.LEAVES)));
        for (Block b : List.of(Blocks.YELLOW_FLOWER, Blocks.STONE_SLAB, Blocks.CHEST, Blocks.TORCH, Blocks.WATER, Blocks.STONE)) assertEquals(false, in1122(b), b.toString());
    }

    @Test
    void until194EverythingThatIsNoFullBlock() {
        for (Block b : List.of(Blocks.AIR, Blocks.YELLOW_FLOWER, Blocks.STONE_SLAB, Blocks.CHEST, Blocks.TORCH, Blocks.WATER)) {
            assertEquals(true, in194(b), b.toString());
            assertEquals(true, Redirects189.superCanBeReplacedByLeaves(b, null, null), b.toString());
        }
        assertEquals(false, in194(Blocks.STONE));
        assertEquals(false, Redirects189.superCanBeReplacedByLeaves(Blocks.STONE, null, null));
    }

    @Test
    void aBlocksOwnAnswerWins() {
        for (boolean answer : new boolean[] {true, false}) {
            Block own = new LightAir1122(answer);
            assertEquals(List.of(answer, answer), List.of(in1122(own), in194(own)));
        }
    }
}
