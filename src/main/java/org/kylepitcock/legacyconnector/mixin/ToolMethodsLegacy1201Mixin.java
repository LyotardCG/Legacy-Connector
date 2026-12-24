package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's swords and shears declared {@code getDestroySpeed} and {@code isCorrectToolForDrops}; 1.21.1 reads both from the item's tool component in
 * {@code Item}, so mods' injections into them had no method to apply to. Put back as plain calls of the inherited ones ({@code E} rows of
 * {@code forward/1.20.1/mixin-targets.tsv}; the one-argument {@code isCorrectToolForDrops(state)} injections follow an {@code M} row here). Hot path: nothing
 * else runs.
 */
@Mixin(value = {SwordItem.class, ShearsItem.class}, priority = 100)
public abstract class ToolMethodsLegacy1201Mixin extends Item {
    protected ToolMethodsLegacy1201Mixin(Properties properties) {
        super(properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return super.isCorrectToolForDrops(stack, state);
    }
}
