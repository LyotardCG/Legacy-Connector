package legacyconnector.v1_12_2.mezz.jei.api;

/**
 * An API a later continuation of JEI 4 (1.12.2) added: ingredients shown as one entry of the list that opens on a click. The modern JEI's
 * list has no such entries, so a group is accepted and its ingredients stay in the list one by one; every ingredient is still found and shown.
 */
public interface ICollapsibleGroupRegistry {
    Builder newGroup(String id, String translationKey);

    interface Builder {
        /** Puts the ingredients of the type that match into the group. */
        <T> Builder addAny(legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType<T> ingredientType, java.util.function.Predicate<T> matcher);

        void build();
    }
}
