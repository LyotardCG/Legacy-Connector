package legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.fluid;

import com.google.common.base.MoreObjects;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack;

/** JEI 4's (1.12.2) helper for fluids. */
public class FluidStackHelper implements legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<FluidStack> {
    /** The fluid's full name (mod and name), or null for one that is not registered. */
    private static legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation name(FluidStack ingredient) {
        String name = FluidRegistry.getDefaultFluidName(ingredient.getFluid());
        return name == null ? null : new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(name);
    }

    /** The first of the same fluid, whatever its amount and tag. */
    @Override
    public FluidStack getMatch(Iterable<FluidStack> ingredients, FluidStack toMatch) {
        for (FluidStack stack : ingredients) if (stack.getFluid() == toMatch.getFluid()) return stack;
        return null;
    }

    @Override
    public String getDisplayName(FluidStack ingredient) {
        return ingredient.getLocalizedName();
    }

    @Override
    public String getUniqueId(FluidStack ingredient) {
        String id = "fluid:" + ingredient.getFluid().getName();
        return ingredient.tag == null ? id : id + ":" + ingredient.tag;
    }

    @Override
    public String getModId(FluidStack ingredient) {
        var name = name(ingredient);
        return name == null ? "" : name.getResourceDomain();
    }

    @Override
    public String getResourceId(FluidStack ingredient) {
        var name = name(ingredient);
        return name == null ? "" : name.getResourcePath();
    }

    /** The fluid's bucket: the game's own for water, lava and milk, else Forge's bucket if it holds exactly this fluid, else none. */
    @Override
    public ItemStack getCheatItemStack(FluidStack ingredient) {
        var fluid = ingredient.getFluid();
        if (fluid == FluidRegistry.WATER) return new ItemStack(Items.WATER_BUCKET);
        if (fluid == FluidRegistry.LAVA) return new ItemStack(Items.LAVA_BUCKET);
        if (fluid.getName().equals("milk")) return new ItemStack(Items.MILK_BUCKET);
        if (FluidRegistry.isUniversalBucketEnabled()) {
            ItemStack bucket = legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidUtil.getFilledBucket(ingredient);
            FluidStack held = legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidUtil.getFluidContained(bucket);
            if (held != null && held.isFluidEqual(ingredient)) return bucket;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public FluidStack copyIngredient(FluidStack ingredient) {
        return ingredient.copy();
    }

    @Override
    public String getErrorInfo(FluidStack ingredient) {
        if (ingredient == null) return "null";
        var fluid = ingredient.getFluid();
        var info = MoreObjects.toStringHelper(FluidStack.class).add("Fluid", fluid == null ? "null" : fluid.getLocalizedName(ingredient)).add("Amount", ingredient.amount);
        if (ingredient.tag != null) info.add("Tag", ingredient.tag);
        return info.toString();
    }
}
