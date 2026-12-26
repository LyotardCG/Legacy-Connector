package org.kylebeep.legacyconnector.compat.jei;

import java.util.Map;
import java.util.TreeMap;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/**
 * What tells two listed stacks of one legacy item apart. NEI and JEI 4 listed every stack an item offers for its creative tabs that differs in damage
 * or NBT (JEI 4: {@code UidMode.FULL}); the modern JEI folds the stacks of an item into one entry unless a subtype interpreter says otherwise.
 */
final class ListedSubtypes {
    private ListedSubtypes() {}

    /** Every component the stack has changed (the legacy tag, damage, enchantments, name, ...), in a fixed order; nothing for a plain stack. */
    static String of(ItemStack stack) {
        var patch = org.kylebeep.legacyconnector.core.LegacyStackData.withoutCaps(stack.getComponentsPatch());
        if (patch.isEmpty()) return IIngredientSubtypeInterpreter.NONE;
        Map<String, String> parts = new TreeMap<>();
        for (var e : patch.entrySet()) parts.put(String.valueOf(e.getKey()), e.getValue().map(String::valueOf).orElse("-"));
        return parts.toString();
    }

    /**
     * The stack that hides an item's listed stacks whatever their damage, as hiding did while they were one entry: JEI matches a plain stack with every
     * stack of its item.
     */
    static ItemStack hidingAnyDamage(ItemStack stack) {
        ItemStack out = stack.copy();
        // back to the item's own value: removing a component the item has by default would be a change of its own
        out.set(DataComponents.DAMAGE, out.getPrototype().get(DataComponents.DAMAGE));
        return out;
    }
}
