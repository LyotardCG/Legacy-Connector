package legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.brewing;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.VanillaTypes;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils;

/** JEI 4's brewing recipe: shown as a modern brewing recipe (added at registration or at runtime with {@code IRecipeRegistry.addRecipe}). */
public class BrewingRecipeWrapper implements legacyconnector.v1_12_2.mezz.jei.api.recipe.IRecipeWrapper {
    /** Every potion a wrapper made, by {@link #uid}, and what each was made from: the brewing steps are counted over all of them. */
    private static final Map<String, Set<String>> MADE_FROM = new HashMap<>();
    private final List<ItemStack> ingredients;
    private final ItemStack potionInput;
    private final ItemStack potionOutput;
    private final List<List<ItemStack>> inputs;
    private final int hashCode;
    /** The number an older constructor was given, or -1: count them. */
    private final int givenSteps;

    public BrewingRecipeWrapper(List<ItemStack> ingredients, ItemStack potionInput, ItemStack potionOutput) {
        this(ingredients, potionInput, potionOutput, -1);
    }

    /** JEI 3 (Minecraft 1.9.4 to 1.11.2) and early JEI 4: the caller counts the steps. */
    public BrewingRecipeWrapper(List<ItemStack> ingredients, ItemStack potionInput, ItemStack potionOutput, int brewingSteps) {
        this.ingredients = ingredients;
        this.potionInput = potionInput;
        this.potionOutput = potionOutput;
        this.givenSteps = brewingSteps;
        synchronized (MADE_FROM) {
            MADE_FROM.computeIfAbsent(uid(potionOutput), k -> new HashSet<>()).add(uid(potionInput));
        }
        this.inputs = List.of(List.of(potionInput), List.of(potionInput), List.of(potionInput), ingredients);
        ItemStack first = ingredients.get(0);
        this.hashCode = Objects.hash(potionInput.getItem(), type(potionInput), potionOutput.getItem(), type(potionOutput), first.getItem(), first.getMetadata());
    }

    private static Object type(ItemStack potion) {
        return PotionUtils.getPotionFromItem(potion).getRegistryName();
    }

    /** The potion item and its type (JEI 4's stack helper told potions apart by both). */
    private static String uid(ItemStack potion) {
        return legacyconnector.v1_12_2.mezz.jei.Internal.getStackHelper().getUniqueIdentifierForStack(potion) + ":" + type(potion);
    }

    @Override
    public void getIngredients(legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredients ingredients) {
        ingredients.setInputLists(VanillaTypes.ITEM, inputs);
        ingredients.setOutput(VanillaTypes.ITEM, potionOutput);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List getInputs() {
        return inputs;
    }

    /** The number of brewing steps from a water bottle, when it is known. */
    @Override
    public void drawInfo(legacyconnector.v1_12_2.net.minecraft.client.Minecraft minecraft, int recipeWidth, int recipeHeight, int mouseX, int mouseY) {
        int steps = getBrewingSteps();
        if (steps == Integer.MAX_VALUE) return;
        minecraft.fontRenderer.drawString(legacyconnector.v1_12_2.mezz.jei.util.Translator.translateToLocalFormatted("gui.jei.category.brewing.steps", steps), 70, 28,
                java.awt.Color.gray.getRGB());
    }

    public List<ItemStack> getIngredients() {
        return ingredients;
    }

    public ItemStack getPotionInput() {
        return potionInput;
    }

    public ItemStack getPotionOutput() {
        return potionOutput;
    }

    /** Steps from a water bottle to the result over the recipes made so far; {@code Integer.MAX_VALUE} when no way is known. */
    public int getBrewingSteps() {
        if (givenSteps >= 0) return givenSteps;
        String water = uid(PotionUtils.addPotionToItemStack(new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.POTIONITEM), legacyconnector.v1_12_2.net.minecraft.init.PotionTypes.WATER));
        synchronized (MADE_FROM) {
            Set<String> seen = new HashSet<>(), step = Set.of(uid(potionOutput));
            for (int steps = 0; !step.isEmpty(); steps++) {
                if (step.contains(water)) return steps;
                seen.addAll(step);
                Set<String> before = new HashSet<>();
                for (String potion : step) before.addAll(MADE_FROM.getOrDefault(potion, Set.of()));
                before.removeAll(seen);
                step = before;
            }
        }
        return Integer.MAX_VALUE;
    }

    /** The same potions (by item and type) from the same ingredients. */
    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof BrewingRecipeWrapper other)) return false;
        if (!samePotion(other.potionInput, potionInput) || !samePotion(other.potionOutput, potionOutput)) return false;
        if (ingredients.size() != other.ingredients.size()) return false;
        for (int i = 0; i < ingredients.size(); i++) if (!ItemStack.areItemStacksEqual(ingredients.get(i), other.ingredients.get(i))) return false;
        return true;
    }

    private static boolean samePotion(ItemStack a, ItemStack b) {
        return a.getItem() == b.getItem() && Objects.equals(type(a), type(b));
    }

    @Override
    public int hashCode() {
        return hashCode;
    }

    @Override
    public String toString() {
        return ingredients + " + [" + potionInput.getItem() + " " + PotionUtils.getPotionFromItem(potionInput).getNamePrefixed("") + "] = [" + potionOutput + " "
                + PotionUtils.getPotionFromItem(potionOutput).getNamePrefixed("") + "]";
    }
}
