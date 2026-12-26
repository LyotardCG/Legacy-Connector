package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** #328: a machine that keeps the ore block it mined hands back a deepslate ore, not the stone one. */
class DeepslateOreDrops1122Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void anOreThatDropsItselfKeepsItsRock() {
        var iron = legacyconnector.v1_12_2.net.minecraft.init.Blocks.IRON_ORE;
        for (var there : new net.minecraft.world.level.block.Block[] {Blocks.DEEPSLATE_IRON_ORE, Blocks.IRON_ORE, Blocks.DEEPSLATE_GOLD_ORE}) {
            var drops = iron.mcc$defaultDrops(iron.getDefaultState(), 0);
            Block.mcc$ofDeepslate(drops, Blocks.IRON_ORE, there.defaultBlockState());
            assertEquals(1, drops.size());
            assertSame(legacyconnector.v1_12_2.net.minecraft.item.Item.getItemFromBlock(iron), drops.get(0).getItem());
            assertSame(there == Blocks.DEEPSLATE_IRON_ORE ? Items.DEEPSLATE_IRON_ORE : Items.IRON_ORE,
                    org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(drops.get(0)).getItem());
            assertSame(Items.RAW_IRON, org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.dropped(drops.get(0)).getItem(), "in the world it is raw iron");
        }
    }
}
