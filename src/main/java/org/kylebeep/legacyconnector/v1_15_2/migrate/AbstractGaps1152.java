package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.inventory.RecipeBookType;

/** Methods 1.16 made abstract that a 1.15.2 class never had to write ({@code forward/1.15.2/mc-defaults.tsv}). */
public final class AbstractGaps1152 {
    private AbstractGaps1152() {}

    /** 1.15 kept one recipe book state for every menu that is no furnace: the crafting one. */
    public static RecipeBookType recipeBookType(Object menu) {
        return RecipeBookType.CRAFTING;
    }

    /** The bow's range (1.15 had no such question). */
    public static int projectileRange(Object weapon) {
        return 15;
    }
}
