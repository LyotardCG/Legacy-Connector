package org.kylepitcock.legacyconnector.v1_12_2.adapter;

import net.minecraft.world.item.ItemStack;

/** An item whose 1.12 use action is an {@code EnumAction} constant a mod added (see {@code ItemCallbacks1122#customUseAction}). */
public interface CustomUseAction1122 {
    boolean legacyconnector$customUseAction(ItemStack stack);
}
