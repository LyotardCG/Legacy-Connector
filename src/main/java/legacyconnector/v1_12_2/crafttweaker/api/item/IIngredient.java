package legacyconnector.v1_12_2.crafttweaker.api.item;

import java.util.List;
import legacyconnector.v1_12_2.crafttweaker.api.liquid.ILiquidStack;

/**
 * The item alternatives exposed by a 1.12 CraftTweaker ingredient. The original's {@code transform}/{@code applyTransform} (with a player) are not
 * here: their signatures name {@code IPlayer}, which the shim does not have. The defaults are for ingredients that only list their alternatives.
 */
public interface IIngredient {
    Object getInternal();
    int getAmount();
    IIngredient amount(int amount);
    List<IItemStack> getItems();

    /** CraftTweaker 4 ingredients may also describe liquid alternatives. */
    default List<ILiquidStack> getLiquids() {
        return List.of();
    }

    default IItemStack[] getItemArray() {
        return getItems().toArray(IItemStack[]::new);
    }

    /** The name a script gave the ingredient, null for none. */
    default String getMark() {
        return null;
    }

    default IIngredient marked(String mark) {
        return new IngredientOr(new IIngredient[] {this}, mark, IngredientItem.NO_CONDITIONS, IngredientItem.NO_TRANSFORMERS);
    }

    default IIngredient or(IIngredient other) {
        return new IngredientOr(this, other);
    }

    default IIngredient only(IItemCondition condition) {
        throw new UnsupportedOperationException(getClass().getSimpleName() + " can't have conditions");
    }

    default IIngredient transformNew(IItemTransformerNew transformer) {
        return new IngredientOr(new IIngredient[] {this}, null, IngredientItem.NO_CONDITIONS, new IItemTransformerNew[] {transformer});
    }

    default boolean matches(IItemStack item) {
        if (item == null) return false;
        for (IItemStack each : getItems()) if (each != null && each.matches(item)) return true;
        return false;
    }

    default boolean matchesExact(IItemStack item) {
        if (item == null) return false;
        for (IItemStack each : getItems()) if (each != null && each.matchesExact(item)) return true;
        return false;
    }

    default boolean matches(ILiquidStack liquid) {
        return false;
    }

    /** Whether every item the other ingredient stands for matches this one. */
    default boolean contains(IIngredient ingredient) {
        if (ingredient == null) return false;
        for (IItemStack each : ingredient.getItems()) if (!matches(each)) return false;
        return true;
    }

    default IItemStack applyNewTransform(IItemStack item) {
        return item;
    }

    default boolean hasNewTransformers() {
        return false;
    }

    /** Transformers that take the player: always none, see the class comment. */
    default boolean hasTransformers() {
        return false;
    }

    /** The ingredient as a script writes it. */
    default String toCommandString() {
        return toString();
    }
}
