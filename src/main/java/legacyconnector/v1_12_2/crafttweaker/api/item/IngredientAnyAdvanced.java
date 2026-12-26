package legacyconnector.v1_12_2.crafttweaker.api.item;

import java.util.List;
import legacyconnector.v1_12_2.crafttweaker.api.liquid.ILiquidStack;

/** Anything, with a mark, conditions or transformers. The original's constructor also takes transformers with a player, which the shim lacks. */
public class IngredientAnyAdvanced implements IIngredient {
    private final String mark;
    private final IItemCondition[] conditions;
    private final IItemTransformerNew[] transformerNews;

    public IngredientAnyAdvanced(String mark, IItemCondition[] conditions, IItemTransformerNew[] transformerNews) {
        this.mark = mark;
        this.conditions = conditions;
        this.transformerNews = transformerNews;
    }

    @Override public String getMark() { return mark; }
    @Override public int getAmount() { return 1; }
    @Override public List<IItemStack> getItems() { return List.of(); }
    @Override public IIngredient amount(int amount) { return new IngredientStack(this, amount); }
    @Override public IIngredient marked(String mark) { return new IngredientAnyAdvanced(mark, conditions, transformerNews); }
    @Override public IIngredient only(IItemCondition condition) {
        return new IngredientAnyAdvanced(mark, IngredientItem.mcc$append(conditions, condition), transformerNews);
    }
    @Override public IIngredient transformNew(IItemTransformerNew transformer) {
        return new IngredientAnyAdvanced(mark, conditions, IngredientItem.mcc$append(transformerNews, transformer));
    }
    @Override public boolean matches(IItemStack item) { return IngredientItem.mcc$all(conditions, item); }
    @Override public boolean matchesExact(IItemStack item) { return IngredientItem.mcc$all(conditions, item); }
    @Override public boolean matches(ILiquidStack liquid) { return true; }
    /** The original has no null check here: an absent ingredient is put to the conditions like an empty slot. */
    @Override public boolean contains(IIngredient ingredient) {
        return ingredient == null ? matches((IItemStack) null) : IIngredient.super.contains(ingredient);
    }
    @Override public IItemStack applyNewTransform(IItemStack item) { return IngredientItem.mcc$transform(transformerNews, item); }
    @Override public boolean hasNewTransformers() { return transformerNews.length > 0; }
    @Override public Object getInternal() { return IngredientAny.INTERNAL_ANY; }
    @Override public String toCommandString() { return "<*>"; }
}
