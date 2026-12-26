package legacyconnector.v1_7_10.codechicken.nei.api;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** A predicate on item stacks (NEI subsets, search). */
public interface ItemFilter {
    boolean matches(ItemStack item);

    /** Gives the filter of the moment (the search field). */
    interface ItemFilterProvider {
        ItemFilter getFilter();
    }

    /** Ignores nothing: accepts every stack. */
    ItemFilter ALL = item -> true;
}
