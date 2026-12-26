package legacyconnector.v1_12_2.crafttweaker.api.item;

import java.util.List;
import java.util.StringJoiner;

/** A quantity applied to an ingredient. Legacy integrations reflect on the ingredient field. */
public class IngredientStack implements IIngredient {
    private final IIngredient ingredient;
    private final int amount;

    public IngredientStack(IIngredient ingredient, int amount) {
        this.ingredient = ingredient;
        this.amount = amount;
    }

    @Override public String getMark() { return ingredient.getMark(); }
    @Override public Object getInternal() { return ingredient; }
    @Override public int getAmount() { return amount; }
    @Override public List<IItemStack> getItems() { return ingredient.getItems(); }
    @Override public IIngredient amount(int amount) { return new IngredientStack(ingredient, amount); }

    @Override
    public IItemStack[] getItemArray() {
        IItemStack[] items = ingredient.getItemArray();
        for (int i = 0; i < items.length; i++) items[i] = items[i].withAmount(amount);
        return items;
    }

    @Override public IIngredient marked(String mark) { return new IngredientStack(ingredient.marked(mark), amount); }
    @Override public IIngredient only(IItemCondition condition) { return new IngredientStack(ingredient.only(condition), amount); }
    @Override public IIngredient transformNew(IItemTransformerNew transformer) { return new IngredientStack(ingredient.transformNew(transformer), amount); }

    @Override
    public boolean matches(IItemStack item) {
        return item != null && item.getAmount() >= amount && ingredient.matches(item);
    }

    @Override
    public boolean matchesExact(IItemStack item) {
        return item != null && item.getAmount() >= amount && ingredient.matchesExact(item);
    }

    @Override public boolean contains(IIngredient other) { return ingredient.contains(other); }
    @Override public IItemStack applyNewTransform(IItemStack item) { return ingredient.applyNewTransform(item); }
    @Override public boolean hasNewTransformers() { return ingredient.hasNewTransformers(); }
    @Override public boolean hasTransformers() { return ingredient.hasTransformers(); }
    @Override public String toCommandString() { return ingredient.toCommandString() + " * " + amount; }

    @Override
    public String toString() {
        StringJoiner names = new StringJoiner(",", "(Ingredients) ", "");
        List<IItemStack> items = ingredient.getItems();
        if (items != null) for (IItemStack item : items) names.add(item == null ? "null" : item.getName());
        return names.toString();
    }
}
