package legacyconnector.v1_12_2.crafttweaker.api.oredict;

import java.util.List;
import legacyconnector.v1_12_2.crafttweaker.api.item.IIngredient;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemCondition;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemTransformerNew;
import legacyconnector.v1_12_2.crafttweaker.api.item.IngredientItem;
import legacyconnector.v1_12_2.crafttweaker.api.item.IngredientStack;

/** An ore entry with a mark, conditions or transformers. The original's constructor also takes transformers with a player, which the shim lacks. */
public class IngredientOreDict implements IIngredient {
    private final IOreDictEntry entry;
    private final String mark;
    private final IItemCondition[] conditions;
    private final IItemTransformerNew[] transformerNews;

    public IngredientOreDict(IOreDictEntry entry, String mark, IItemCondition[] conditions, IItemTransformerNew[] transformerNews) {
        this.entry = entry;
        this.mark = mark;
        this.conditions = conditions;
        this.transformerNews = transformerNews;
    }

    @Override public String getMark() { return mark; }
    @Override public int getAmount() { return 1; }
    @Override public List<IItemStack> getItems() { return entry.getItems(); }
    @Override public IIngredient amount(int amount) { return new IngredientStack(this, amount); }
    @Override public IIngredient marked(String mark) { return new IngredientOreDict(entry, mark, conditions, transformerNews); }
    @Override public IIngredient only(IItemCondition condition) {
        return new IngredientOreDict(entry, mark, IngredientItem.mcc$append(conditions, condition), transformerNews);
    }
    @Override public IIngredient transformNew(IItemTransformerNew transformer) {
        return new IngredientOreDict(entry, mark, conditions, IngredientItem.mcc$append(transformerNews, transformer));
    }
    @Override public boolean matches(IItemStack item) { return entry.matches(item) && IngredientItem.mcc$all(conditions, item); }
    @Override public boolean matchesExact(IItemStack item) { return entry.matchesExact(item) && IngredientItem.mcc$all(conditions, item); }
    @Override public boolean contains(IIngredient ingredient) { return entry.contains(ingredient); }
    @Override public IItemStack applyNewTransform(IItemStack item) { return IngredientItem.mcc$transform(transformerNews, item); }
    @Override public boolean hasNewTransformers() { return transformerNews.length > 0; }
    @Override public Object getInternal() { return entry.getInternal(); }
    @Override public String toCommandString() { return entry.toCommandString(); }
}
