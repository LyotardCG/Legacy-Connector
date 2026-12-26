package org.kylebeep.legacyconnector.v1_7_10.adapter;

/** A modern item that stands for one metadata variant of a legacy item. */
public interface LegacyItemHolder {
    Object legacyItem();

    int legacyMeta();

    /**
     * The metadata that tells recipe viewers two stacks of an item apart, or null. An item without subtypes uses its damage value as a state (a wand is
     * crafted with damage 50 and listed with 0): asking for its recipes finds those of every value, as it did in versions that compared the item alone.
     */
    static Integer recipeSubtype(net.minecraft.world.item.ItemStack stack) {
        Integer meta = stack.get(org.kylebeep.legacyconnector.core.data.CompatComponents.legacyMeta());
        if (meta == null || !(stack.getItem() instanceof LegacyItemHolder holder)) return meta;
        return holder.legacyItem() instanceof legacyconnector.v1_7_10.net.minecraft.item.Item item && !item.getHasSubtypes() ? null : meta;
    }
}
