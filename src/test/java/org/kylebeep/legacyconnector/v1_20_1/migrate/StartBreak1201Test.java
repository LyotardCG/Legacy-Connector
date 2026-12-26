package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge's {@code onBlockStartBreak}: only an item with its own answer is asked, and its answer counts. */
class StartBreak1201Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theItemsOwnAnswerCounts() {
        BlockPos pos = new BlockPos(1, 2, 3);
        ItemStack stack = new ItemStack(Items.STICK);
        BlockPos[] seen = new BlockPos[1];
        StartBreak1201.Asked keeps = (s, p, player) -> {
            assertSame(stack, s);
            seen[0] = p;
            return true;
        };
        assertTrue(StartBreak1201.asked(keeps, stack, pos, null));
        assertSame(pos, seen[0]);
        assertFalse(StartBreak1201.asked((StartBreak1201.Asked) (s, p, player) -> false, stack, pos, null));
    }

    @Test
    void anyOtherItemLetsTheBreakGoOn() {
        assertFalse(StartBreak1201.stack(new ItemStack(Items.DIAMOND_PICKAXE), BlockPos.ZERO, null));
        assertFalse(StartBreak1201.stack(ItemStack.EMPTY, BlockPos.ZERO, null));
        assertFalse(StartBreak1201.goesOn(Items.STICK, new ItemStack(Items.STICK), BlockPos.ZERO, null));
    }
}
