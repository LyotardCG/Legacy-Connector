package legacyconnector.v1_12_2.crafttweaker.api.item;

/** What a recipe leaves in the grid for an ingredient ({@code ingredient.transformNew(...)}). */
public interface IItemTransformerNew {
    IItemStack transform(IItemStack stack);
}
