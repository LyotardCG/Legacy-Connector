package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The item a block cached on its first {@code asItem()} call (BlockItems1182). */
@Mixin(Block.class)
public interface BlockItemCacheAccess {
    @Accessor("item")
    Item legacyconnector$cachedItem();

    @Accessor("item")
    void legacyconnector$setCachedItem(Item item);
}
