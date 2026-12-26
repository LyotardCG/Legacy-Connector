package org.kylebeep.legacyconnector.v1_10_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * A stack of size 0 as a recipe's ingredient, a furnace input or an ore dictionary entry. Up to 1.10.2 those compared item and damage and never looked at the
 * size, so {@code new ItemStack(item, 0, meta)} was as good as one of size 1; since 1.11 such a stack is empty and stands for nothing.
 */
public final class ZeroSizeStacks1102 {
    private ZeroSizeStacks1102() {}

    /** The stack a recipe is to be made of: one of size 1 for a mod of 1.8.9 to 1.10.2 that gave one of size 0. The caller is looked up only then. */
    public static ItemStack ingredient(ItemStack stack) {
        return namesItem(stack) ? ingredient(stack, LegacyCallers.callerWrittenFor()) : stack;
    }

    static ItemStack ingredient(ItemStack stack, String version) {
        if (!namesItem(stack) || !comparedWithoutSize(version)) return stack;
        ItemStack one = new ItemStack(stack.getItem(), 1, stack.getMetadata());
        if (stack.getTagCompound() != null) one.setTagCompound(stack.getTagCompound().copy());
        return one;
    }

    private static boolean namesItem(ItemStack stack) {
        return stack != null && stack != ItemStack.EMPTY && stack.isEmpty() && stack.getItem() != null && stack.getItem() != Items.AIR;
    }

    static boolean comparedWithoutSize(String version) {
        return version != null && version.matches("1\\.(8|9|10)(\\..*)?");
    }
}
