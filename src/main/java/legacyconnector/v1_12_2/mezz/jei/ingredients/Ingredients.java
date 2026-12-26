package legacyconnector.v1_12_2.mezz.jei.ingredients;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** JEI 4's (1.12.2) record of what a recipe takes and makes. Mods make one to ask a wrapper of theirs what it contains. */
@SuppressWarnings({"rawtypes", "unchecked"})
public class Ingredients implements legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredients {
    private final Map<IIngredientType, List<List>> inputs = new IdentityHashMap<>();
    private final Map<IIngredientType, List<List>> outputs = new IdentityHashMap<>();

    private static <T> IIngredientType<T> type(Class<? extends T> ingredientClass) {
        return legacyconnector.v1_12_2.mezz.jei.Internal.getIngredientRegistry().getIngredientType(ingredientClass);
    }

    /** Every slot's list with the subtypes of its ingredients written out. */
    private static <T> List<List> expand(IIngredientType<T> type, List<List<T>> slots) {
        var helper = legacyconnector.v1_12_2.mezz.jei.Internal.getIngredientRegistry().getIngredientHelper(type);
        List<List> out = new ArrayList<>();
        for (List<T> slot : slots) out.add(helper.expandSubtypes(slot));
        return out;
    }

    private static <T> List<List<T>> singles(List<T> ingredients) {
        List<List<T>> out = new ArrayList<>();
        for (T ingredient : ingredients) out.add(Collections.singletonList(ingredient));
        return out;
    }

    private static Map<IIngredientType, List> flat(Map<IIngredientType, List<List>> slots) {
        Map<IIngredientType, List> out = new IdentityHashMap<>();
        slots.forEach((type, lists) -> {
            List all = new ArrayList();
            for (List list : lists) all.addAll(list);
            out.put(type, all);
        });
        return out;
    }

    @Override
    public <T> void setInput(IIngredientType<T> ingredientType, T input) {
        setInputs(ingredientType, Collections.singletonList(input));
    }

    @Override
    public <T> void setInputs(IIngredientType<T> ingredientType, List<T> input) {
        inputs.put(ingredientType, expand(ingredientType, singles(input)));
    }

    @Override
    public <T> void setInputLists(IIngredientType<T> ingredientType, List<List<T>> inputs) {
        this.inputs.put(ingredientType, expand(ingredientType, inputs));
    }

    @Override
    public <T> void setOutput(IIngredientType<T> ingredientType, T output) {
        setOutputs(ingredientType, Collections.singletonList(output));
    }

    @Override
    public <T> void setOutputs(IIngredientType<T> ingredientType, List<T> outputs) {
        this.outputs.put(ingredientType, expand(ingredientType, singles(outputs)));
    }

    @Override
    public <T> void setOutputLists(IIngredientType<T> ingredientType, List<List<T>> outputs) {
        this.outputs.put(ingredientType, expand(ingredientType, outputs));
    }

    @Override
    public <T> List<List<T>> getInputs(IIngredientType<T> ingredientType) {
        List<List> found = inputs.get(ingredientType);
        return found == null ? Collections.emptyList() : (List<List<T>>) (List) found;
    }

    @Override
    public <T> List<List<T>> getOutputs(IIngredientType<T> ingredientType) {
        List<List> found = outputs.get(ingredientType);
        return found == null ? Collections.emptyList() : (List<List<T>>) (List) found;
    }

    @Override
    public void setInputIngredients(List<legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient> inputs) {
        List<List<ItemStack>> slots = new ArrayList<>();
        for (var ingredient : inputs) slots.add(legacyconnector.v1_12_2.mezz.jei.Internal.getStackHelper().toItemStackList(ingredient));
        setInputLists(legacyconnector.v1_12_2.mezz.jei.api.ingredients.VanillaTypes.ITEM, slots);
    }

    // the same by class, as JEI 3 had it
    @Override
    public <T> void setInput(Class<? extends T> ingredientClass, T input) {
        setInput(Ingredients.<T>type(ingredientClass), input);
    }

    @Override
    public <T> void setInputs(Class<? extends T> ingredientClass, List<T> input) {
        setInputs(Ingredients.<T>type(ingredientClass), input);
    }

    @Override
    public <T> void setInputLists(Class<? extends T> ingredientClass, List<List<T>> inputs) {
        setInputLists(Ingredients.<T>type(ingredientClass), inputs);
    }

    @Override
    public <T> void setOutput(Class<? extends T> ingredientClass, T output) {
        setOutput(Ingredients.<T>type(ingredientClass), output);
    }

    @Override
    public <T> void setOutputs(Class<? extends T> ingredientClass, List<T> outputs) {
        setOutputs(Ingredients.<T>type(ingredientClass), outputs);
    }

    @Override
    public <T> void setOutputLists(Class<? extends T> ingredientClass, List<List<T>> outputs) {
        setOutputLists(Ingredients.<T>type(ingredientClass), outputs);
    }

    @Override
    public <T> List<List<T>> getInputs(Class<? extends T> ingredientClass) {
        return getInputs(Ingredients.<T>type(ingredientClass));
    }

    @Override
    public <T> List<List<T>> getOutputs(Class<? extends T> ingredientClass) {
        return getOutputs(Ingredients.<T>type(ingredientClass));
    }

    /** All inputs of each type, the slots run together. */
    public Map<IIngredientType, List> getInputIngredients() {
        return flat(inputs);
    }

    public Map<IIngredientType, List> getOutputIngredients() {
        return flat(outputs);
    }
}
