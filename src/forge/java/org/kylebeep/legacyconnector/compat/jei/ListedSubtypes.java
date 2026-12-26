package org.kylebeep.legacyconnector.compat.jei;

import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Forge 1.20.1 version: what tells two listed stacks of one legacy item apart is the stack's tag (legacy metadata, damage, enchantments, name, ...). */
final class ListedSubtypes {
    private ListedSubtypes() {}

    static String of(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || tag.isEmpty() ? IIngredientSubtypeInterpreter.NONE : tag.toString();
    }

    /** The stack that hides an item's listed stacks whatever their damage. */
    static ItemStack hidingAnyDamage(ItemStack stack) {
        ItemStack out = stack.copy();
        out.removeTagKey(ItemStack.TAG_DAMAGE);
        return out;
    }
}
