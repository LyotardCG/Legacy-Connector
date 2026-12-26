package legacyconnector.v1_12_2.crafttweaker.api.item;

import java.util.Arrays;
import java.util.List;
import legacyconnector.v1_12_2.crafttweaker.api.liquid.ILiquidStack;

/** An item with a mark, conditions or transformers. The constructor of the original also takes transformers with a player, which the shim lacks. */
public class IngredientItem implements IIngredient {
    static final IItemCondition[] NO_CONDITIONS = {};
    static final IItemTransformerNew[] NO_TRANSFORMERS = {};

    private final IItemStack item;
    private final String mark;
    private final IItemCondition[] conditions;
    private final IItemTransformerNew[] transformerNews;

    public IngredientItem(IItemStack item, String mark, IItemCondition[] conditions, IItemTransformerNew[] transformerNews) {
        this.item = item;
        this.mark = mark;
        this.conditions = conditions;
        this.transformerNews = transformerNews;
    }

    /** What {@code item.marked(...)} makes. */
    public static IngredientItem mcc$marked(IItemStack item, String mark) {
        return new IngredientItem(item, mark, NO_CONDITIONS, NO_TRANSFORMERS);
    }

    public static IngredientItem mcc$only(IItemStack item, IItemCondition condition) {
        return new IngredientItem(item, null, new IItemCondition[] {condition}, NO_TRANSFORMERS);
    }

    public static IngredientItem mcc$transformNew(IItemStack item, IItemTransformerNew transformer) {
        return new IngredientItem(item, null, NO_CONDITIONS, new IItemTransformerNew[] {transformer});
    }

    public static <T> T[] mcc$append(T[] values, T value) {
        T[] longer = Arrays.copyOf(values, values.length + 1);
        longer[values.length] = value;
        return longer;
    }

    public static boolean mcc$all(IItemCondition[] conditions, IItemStack item) {
        for (IItemCondition condition : conditions) if (!condition.matches(item)) return false;
        return true;
    }

    public static IItemStack mcc$transform(IItemTransformerNew[] transformers, IItemStack item) {
        for (IItemTransformerNew transformer : transformers) item = transformer.transform(item);
        return item;
    }

    @Override public String getMark() { return mark; }
    @Override public int getAmount() { return item.getAmount(); }
    @Override public List<IItemStack> getItems() { return List.of(item); }
    @Override public IIngredient amount(int amount) { return new IngredientStack(this, amount); }
    @Override public IIngredient marked(String mark) { return new IngredientItem(item, mark, conditions, transformerNews); }
    @Override public IIngredient only(IItemCondition condition) {
        return new IngredientItem(item, mark, mcc$append(conditions, condition), transformerNews);
    }
    @Override public IIngredient transformNew(IItemTransformerNew transformer) {
        return new IngredientItem(item, mark, conditions, mcc$append(transformerNews, transformer));
    }
    @Override public boolean matches(IItemStack other) { return item.matches(other) && mcc$all(conditions, other); }
    @Override public boolean matchesExact(IItemStack other) { return item.matchesExact(other) && mcc$all(conditions, other); }
    @Override public boolean matches(ILiquidStack liquid) { return false; }
    @Override public IItemStack applyNewTransform(IItemStack other) { return mcc$transform(transformerNews, other); }
    @Override public boolean hasNewTransformers() { return transformerNews.length > 0; }
    @Override public Object getInternal() { return item.getInternal(); }
    @Override public String toString() { return "(Ingredient) " + item; }
    @Override public String toCommandString() { return item.toCommandString(); }
}
