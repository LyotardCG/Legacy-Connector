package legacyconnector.v1_12_2.crafttweaker.mc1120.item;

import java.util.Arrays;
import java.util.Objects;
import legacyconnector.v1_12_2.crafttweaker.api.item.IIngredient;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;
import legacyconnector.v1_12_2.crafttweaker.api.minecraft.CraftTweakerMC;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;

/** A script's ingredient as a recipe ingredient. The script's object decides what fits: its conditions count, and {@code <*>} takes anything. */
public class VanillaIngredient extends Ingredient {
    private final IIngredient ingredient;

    public VanillaIngredient(IIngredient ingredient) {
        super(0);
        this.ingredient = ingredient;
    }

    public IIngredient getIngredient() {
        return ingredient;
    }

    /** The original leaves a null in the list for a script item no mod has; here it is left out. */
    @Override
    public ItemStack[] getMatchingStacks() {
        IItemStack[] items = ingredient.getItemArray();
        return items == null ? new ItemStack[0] : Arrays.stream(CraftTweakerMC.getItemStacks(items)).filter(Objects::nonNull).toArray(ItemStack[]::new);
    }

    @Override
    public boolean apply(ItemStack stack) {
        return ingredient.matches(CraftTweakerMC.getIItemStack(stack));
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public boolean mcc$ownMatching() {
        return true;
    }
}
