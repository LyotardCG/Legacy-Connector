package org.kylebeep.legacyconnector.v1_12_2.adapter;

import legacyconnector.v1_12_2.net.minecraft.item.ItemBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.Allocated;

/** The modern item of a 1.12.2 ItemBlock, without a registry. */
public final class BlockItemsForTests {
    private BlockItemsForTests() {}

    /** Whether the item's block lets itself be placed there against the block below. */
    public static boolean agrees(ItemBlock legacy, Level level, BlockPos pos) throws ReflectiveOperationException {
        var item = Allocated.of(Legacy1122BlockItem.class);
        Allocated.set(item, Legacy1122BlockItem.class, "legacy", legacy);
        return item.blockAgrees(level, pos, Direction.UP);
    }
}
