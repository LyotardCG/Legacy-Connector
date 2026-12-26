package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyRarityPoint;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OverrideHooks1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@code Item.getRarity(ItemStack)} went in 1.20.5. Legacy injections into it land here ({@code R} and {@code E} rows), and {@code ItemStack.getRarity}
 * asks it ({@code ItemStackLegacyRarityMixin}). The layer's own name keeps it from meeting a {@code getRarity} of a 1.21.1 mod's item. Applied before
 * mods' mixins (priority).
 */
@Mixin(value = Item.class, priority = 100)
public abstract class ItemLegacyRarityMixin implements LegacyRarityPoint {
    @Override
    public Rarity lc$getRarity(ItemStack stack) {
        return OverrideHooks1201.stackRarity(stack);
    }
}
