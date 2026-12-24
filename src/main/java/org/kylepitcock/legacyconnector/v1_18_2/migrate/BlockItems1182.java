package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.kylepitcock.legacyconnector.mixin.BlockItemCacheAccess;

/**
 * A block caches its item on the first {@code asItem()} call. On Forge a mod's deferred items were registered before its own handlers of the item
 * registry event ran, so a handler that asked a block for its item (a composter list, a block's drop) found it. The layer posts the legacy item event
 * from its own bus, before some mods' buses had their deferred items: such a block cached air, and its item was an empty stack everywhere (creative
 * tab, pick block, composter). Once every mod bus has had its items, a cached air whose block now has an item is cleared, so the next call finds it.
 */
public final class BlockItems1182 {
    private BlockItems1182() {}

    /** Clears every cached air of a block that has an item now; answers how many. */
    public static int refresh() {
        int fixed = 0;
        for (Block block : BuiltInRegistries.BLOCK) if (refresh(block)) fixed++;
        return fixed;
    }

    static boolean refresh(Block block) {
        BlockItemCacheAccess access = (BlockItemCacheAccess) block;
        if (access.legacyconnector$cachedItem() != Items.AIR) return false;
        Item now = Item.BY_BLOCK.get(block);
        if (now == null || now == Items.AIR) return false;
        access.legacyconnector$setCachedItem(null);
        return true;
    }
}
