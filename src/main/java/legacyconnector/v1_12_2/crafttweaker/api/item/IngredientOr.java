package legacyconnector.v1_12_2.crafttweaker.api.item;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import legacyconnector.v1_12_2.crafttweaker.api.liquid.ILiquidStack;

/** Several ingredients of which any one will do ({@code a | b}). An element may be null: it stands for the empty slot. */
public class IngredientOr implements IIngredient {
    private final IIngredient[] elements;
    private final String mark;
    /** Kept and handed on, never asked: the original's matches does not look at them either. */
    private final IItemCondition[] conditions;
    private final IItemTransformerNew[] transformerNews;

    public IngredientOr(IIngredient[] elements) {
        this(elements, null, IngredientItem.NO_CONDITIONS, IngredientItem.NO_TRANSFORMERS);
    }

    public IngredientOr(IIngredient a, IIngredient b) {
        this(new IIngredient[] {a, b});
    }

    /** The original also takes transformers with a player, which the shim lacks. */
    public IngredientOr(IIngredient[] elements, String mark, IItemCondition[] conditions, IItemTransformerNew[] transformerNews) {
        this.elements = elements;
        this.mark = mark;
        this.conditions = conditions;
        this.transformerNews = transformerNews;
    }

    @Override public String getMark() { return mark; }
    @Override public int getAmount() { return elements[0].getAmount(); }

    /** A null element adds a null only where another element listed one already: the original asked its list the wrong way round. */
    @Override
    public List<IItemStack> getItems() {
        List<IItemStack> out = new ArrayList<>();
        for (IIngredient element : elements) {
            if (element != null) out.addAll(element.getItems());
            else if (out.contains(null)) out.add(null);
        }
        return out;
    }

    @Override
    public List<ILiquidStack> getLiquids() {
        List<ILiquidStack> out = new ArrayList<>();
        for (IIngredient element : elements) if (element != null) out.addAll(element.getLiquids());
        return out;
    }

    @Override
    public IIngredient amount(int amount) {
        IIngredient[] out = new IIngredient[elements.length];
        for (int i = 0; i < out.length; i++) if (elements[i] != null) out[i] = elements[i].amount(amount);
        return new IngredientOr(out);
    }

    @Override public IIngredient or(IIngredient other) { return new IngredientOr(IngredientItem.mcc$append(elements, other)); }
    @Override public IIngredient marked(String mark) { return new IngredientOr(elements, mark, conditions, transformerNews); }
    @Override public IIngredient only(IItemCondition condition) {
        return new IngredientOr(elements, mark, IngredientItem.mcc$append(conditions, condition), transformerNews);
    }
    @Override public IIngredient transformNew(IItemTransformerNew transformer) {
        return new IngredientOr(elements, mark, conditions, IngredientItem.mcc$append(transformerNews, transformer));
    }

    @Override
    public boolean matches(IItemStack item) {
        for (IIngredient element : elements) if (element == null ? item == null : element.matches(item)) return true;
        return false;
    }

    @Override
    public boolean matchesExact(IItemStack item) {
        for (IIngredient element : elements) if (element == null ? item == null : element.matchesExact(item)) return true;
        return false;
    }

    @Override
    public boolean matches(ILiquidStack liquid) {
        for (IIngredient element : elements) if (element == null ? liquid == null : element.matches(liquid)) return true;
        return false;
    }

    @Override
    public boolean contains(IIngredient ingredient) {
        if (ingredient == null) return matches((IItemStack) null) || matches((ILiquidStack) null);
        for (IItemStack item : ingredient.getItems()) if (!matches(item)) return false;
        return true;
    }

    @Override
    public IItemStack applyNewTransform(IItemStack item) {
        boolean transformed = false;
        for (IIngredient element : elements) {
            if (element == null || !element.matches(item) || !element.hasNewTransformers()) continue;
            item = element.applyNewTransform(item);
            transformed = true;
        }
        if (transformerNews.length == 0 && !transformed) return ItemStackUnknown.INSTANCE;
        return IngredientItem.mcc$transform(transformerNews, item);
    }

    @Override
    public boolean hasNewTransformers() {
        for (IIngredient element : elements) if (element != null && element.hasNewTransformers()) return true;
        return transformerNews.length > 0;
    }

    /** The elements, as an {@code IIngredient[]}. */
    @Override public Object getInternal() { return elements; }

    @Override
    public String toCommandString() {
        if (elements.length == 0) return "ERROR";
        StringJoiner out = new StringJoiner(" | ");
        for (IIngredient element : elements) out.add(element == null ? "null" : element.toCommandString());
        return out.toString();
    }

    @Override public String toString() { return toCommandString(); }
}
