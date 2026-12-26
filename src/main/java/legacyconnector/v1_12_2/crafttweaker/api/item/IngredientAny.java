package legacyconnector.v1_12_2.crafttweaker.api.item;

import java.util.List;
import legacyconnector.v1_12_2.crafttweaker.api.liquid.ILiquidStack;

/** Anything at all ({@code <*>}). */
public class IngredientAny implements IIngredient {
    public static final IngredientAny INSTANCE = new IngredientAny();
    public static Object INTERNAL_ANY = null;

    private IngredientAny() {}

    @Override public String getMark() { return null; }
    @Override public int getAmount() { return -1; }
    /** Null, as in the original: "any" has no list of items. */
    @Override public List<IItemStack> getItems() { return null; }
    @Override public IItemStack[] getItemArray() { return new IItemStack[0]; }
    @Override public List<ILiquidStack> getLiquids() { return null; }
    @Override public IIngredient amount(int amount) { return new IngredientStack(this, amount); }
    @Override public IIngredient or(IIngredient other) { return this; }
    @Override public IIngredient marked(String mark) {
        return new IngredientAnyAdvanced(mark, IngredientItem.NO_CONDITIONS, IngredientItem.NO_TRANSFORMERS);
    }
    @Override public IIngredient only(IItemCondition condition) {
        return new IngredientAnyAdvanced(null, new IItemCondition[] {condition}, IngredientItem.NO_TRANSFORMERS);
    }
    @Override public IIngredient transformNew(IItemTransformerNew transformer) {
        return new IngredientAnyAdvanced(null, IngredientItem.NO_CONDITIONS, new IItemTransformerNew[] {transformer});
    }
    @Override public boolean matches(IItemStack item) { return true; }
    @Override public boolean matchesExact(IItemStack item) { return true; }
    @Override public boolean matches(ILiquidStack liquid) { return true; }
    @Override public boolean contains(IIngredient ingredient) { return true; }
    @Override public Object getInternal() { return INTERNAL_ANY; }
    @Override public String toString() { return "<*>"; }
}
