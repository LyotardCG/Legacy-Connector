package org.kylebeep.legacyconnector.compat.jei;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Whether a recipe really uses a fluid, or only moves it between containers. A placeholder fluid that stands for a family of
 * stack-dependent fluids (a potion fluid whose stacks carry the potion) is listed bare by machines that offer every fluid
 * to every container (fill and empty recipes of buckets, bottles and tanks); those generic recipes are no reason to keep the bare
 * fluid visible in JEI, a recipe that makes it from something else or turns it into something that is not a container of it is.
 */
final class FluidUseRule {
    private FluidUseRule() {}

    /** One ingredient of a recipe: the fluid itself, a fluid container (item or fluid-handling stack), another fluid, or anything else. */
    enum Part { SAME_FLUID, CONTAINER, OTHER_FLUID, OTHER }

    /** What a recipe takes and makes. JEI gives a slot's alternatives one by one, so a slot that cycles through fluids looks like several fluids. */
    record Recipe(List<Part> in, List<Part> made) {}

    /**
     * The items a recipe takes and gives back: they carry the fluid whether or not they have a tank to ask. Thermal Expansion's Fluid Transposer fills a
     * florb with every fluid there is, and a florb is a plain item with the fluid's name in its tag (#311).
     */
    static <T> Set<T> onBothSides(List<T> in, List<T> out) {
        Set<T> both = new HashSet<>(in);
        both.retainAll(out);
        return both;
    }

    /**
     * A recipe moves the fluid between containers when every ingredient on either side is the fluid itself or a container. A machine page that offers
     * every fluid to one container is a single recipe with all fluids as alternatives (Thermal Expansion's Fluid Transposer has one per tank item, and one
     * for all florbs): fluids on one side only, nothing but containers beside them, and a container among what is on the other side. The other items there
     * are the same page's entries for other fluids, which cannot be told apart.
     */
    static boolean onlyMovesBetweenContainers(Recipe recipe) {
        if (!recipe.in().contains(Part.OTHER_FLUID) && !recipe.made().contains(Part.OTHER_FLUID)) {
            return !recipe.in().contains(Part.OTHER) && !recipe.made().contains(Part.OTHER);
        }
        boolean fills = recipe.in().contains(Part.SAME_FLUID);
        List<Part> fluidSide = fills ? recipe.in() : recipe.made(), filledSide = fills ? recipe.made() : recipe.in();
        return fluidSide.contains(Part.SAME_FLUID) && fluidSide.contains(Part.CONTAINER) && !fluidSide.contains(Part.OTHER)
                && filledSide.contains(Part.CONTAINER) && !filledSide.contains(Part.SAME_FLUID) && !filledSide.contains(Part.OTHER_FLUID);
    }

    /** True when some recipe uses the fluid for something other than a container move. */
    static boolean usedBeyondContainerMoves(List<Recipe> recipes) {
        for (Recipe recipe : recipes) if (!onlyMovesBetweenContainers(recipe)) return true;
        return false;
    }
}
