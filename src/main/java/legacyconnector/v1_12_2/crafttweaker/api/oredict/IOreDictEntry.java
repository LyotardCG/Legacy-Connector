package legacyconnector.v1_12_2.crafttweaker.api.oredict;

import java.util.List;
import legacyconnector.v1_12_2.crafttweaker.api.item.IIngredient;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemCondition;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemTransformerNew;
import legacyconnector.v1_12_2.crafttweaker.api.item.IngredientStack;
import legacyconnector.v1_12_2.crafttweaker.api.minecraft.CraftTweakerMC;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary;

public interface IOreDictEntry extends IIngredient {
    String getName();

    @Override default Object getInternal() { return getName(); }
    @Override default int getAmount() { return 1; }
    @Override default IIngredient amount(int count) { return new IngredientStack(this, count); }

    @Override
    default List<IItemStack> getItems() {
        return OreDictionary.getOres(getName()).stream().map(CraftTweakerMC::getIItemStack).toList();
    }

    default boolean isEmpty() { return OreDictionary.getOres(getName()).isEmpty(); }
    default IItemStack getFirstItem() {
        List<IItemStack> items = getItems();
        return items.isEmpty() ? null : items.get(0);
    }

    /** Whether one of the entry's stacks is this item. */
    default boolean contains(IItemStack item) {
        for (var ore : OreDictionary.getOres(getName())) if (CraftTweakerMC.matches(item, ore)) return true;
        return false;
    }

    @Override default boolean matches(IItemStack item) { return contains(item); }
    @Override default boolean matchesExact(IItemStack item) { return contains(item); }

    @Override
    default boolean contains(IIngredient ingredient) {
        if (ingredient == null) return false;
        for (IItemStack item : ingredient.getItems()) if (!matches(item)) return false;
        return true;
    }

    @Override default IIngredient marked(String mark) {
        return new IngredientOreDict(this, mark, new IItemCondition[0], new IItemTransformerNew[0]);
    }
    @Override default IIngredient only(IItemCondition condition) {
        return new IngredientOreDict(this, null, new IItemCondition[] {condition}, new IItemTransformerNew[0]);
    }
    @Override default IIngredient transformNew(IItemTransformerNew transformer) {
        return new IngredientOreDict(this, null, new IItemCondition[0], new IItemTransformerNew[] {transformer});
    }

    @Override default String toCommandString() { return "<ore:" + getName() + ">"; }
}
