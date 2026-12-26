package legacyconnector.v1_12_2.crafttweaker.api.liquid;

import java.util.List;
import legacyconnector.v1_12_2.crafttweaker.api.item.IIngredient;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemCondition;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;
import legacyconnector.v1_12_2.crafttweaker.api.minecraft.CraftTweakerMC;
import legacyconnector.v1_12_2.crafttweaker.mc1120.item.MCItemStack;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBucket;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidUtil;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.UniversalBucket;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidHandlerItem;

/** CraftTweaker 4's liquid stack. An implementation that only names its liquid is one millibucket of it, like {@code <liquid:name>} in a script. */
public interface ILiquidStack extends IIngredient {
    ILiquidDefinition getDefinition();

    default String getName() {
        return getDefinition().getName();
    }

    default String getDisplayName() {
        var stack = CraftTweakerMC.getLiquidStack(this);
        return stack == null ? getName() : stack.getLocalizedName();
    }

    @Override
    default int getAmount() {
        return 1;
    }

    default ILiquidStack withAmount(int amount) {
        var stack = CraftTweakerMC.getLiquidStack(this);
        if (stack == null) return this;
        stack.amount = amount;
        return CraftTweakerMC.getILiquidStack(stack);
    }

    @Override
    default IIngredient amount(int amount) {
        return withAmount(amount);
    }

    /** The Forge {@code FluidStack}; null when no fluid of that name exists. */
    @Override
    default Object getInternal() {
        return FluidRegistry.getFluidStack(getName(), getAmount());
    }

    @Override
    default List<IItemStack> getItems() {
        return List.of();
    }

    @Override
    default List<ILiquidStack> getLiquids() {
        return List.of(this);
    }

    // Forge's own values, asked with the stack; an unregistered liquid has none and throws, like the original without a fluid
    default int getLuminosity() { return mcc$fluidStack().getFluid().getLuminosity(mcc$fluidStack()); }
    default int getDensity() { return mcc$fluidStack().getFluid().getDensity(mcc$fluidStack()); }
    default int getTemperature() { return mcc$fluidStack().getFluid().getTemperature(mcc$fluidStack()); }
    default int getViscosity() { return mcc$fluidStack().getFluid().getViscosity(mcc$fluidStack()); }
    default boolean isGaseous() { return mcc$fluidStack().getFluid().isGaseous(mcc$fluidStack()); }

    private FluidStack mcc$fluidStack() {
        return (FluidStack) getInternal();
    }

    /** The same liquid, and at least this much of it. */
    @Override
    default boolean matches(ILiquidStack liquid) {
        return liquid != null && getDefinition().getName().equals(liquid.getDefinition().getName()) && getAmount() <= liquid.getAmount();
    }

    /** A container with enough of this liquid in it. */
    @Override
    default boolean matches(IItemStack item) {
        FluidStack held = FluidUtil.getFluidContained(CraftTweakerMC.getItemStack(item));
        return held != null && matches(CraftTweakerMC.getILiquidStack(held));
    }

    @Override
    default boolean matchesExact(IItemStack item) {
        return matches(item);
    }

    @Override
    default boolean contains(IIngredient ingredient) {
        if (ingredient == null) return false;
        List<ILiquidStack> liquids = ingredient.getLiquids();
        if (liquids == null || liquids.isEmpty()) return false;
        for (ILiquidStack liquid : liquids) if (!matches(liquid)) return false;
        return true;
    }

    @Override
    default IIngredient only(IItemCondition condition) {
        throw new UnsupportedOperationException("Liquid stack can't have conditions");
    }

    @Override
    default IIngredient marked(String mark) {
        throw new UnsupportedOperationException("Liquid stack can't be marked");
    }

    /** The emptied container: a recipe that takes a liquid leaves it in the grid. */
    @Override
    default IItemStack applyNewTransform(IItemStack item) {
        ItemStack container = CraftTweakerMC.getItemStack(item);
        Item kind = container.getItem();
        if (kind instanceof ItemBucket || kind instanceof UniversalBucket
                || kind == Items.MILK_BUCKET || kind == Items.WATER_BUCKET || kind == Items.LAVA_BUCKET) {
            return new MCItemStack(new ItemStack(Items.BUCKET, 1));
        }
        IFluidHandlerItem handler = FluidUtil.getFluidHandler(container);
        if (handler == null) return CraftTweakerMC.getIItemStack(ForgeHooks.getContainerItem(container));
        handler.drain(mcc$fluidStack().copy(), true);
        // The original gives back the stack it handed in, which Forge's handler had drained; the shim's handler works on a copy of its own.
        return MCItemStack.createNonCopy(handler.getContainer());
    }

    @Override
    default boolean hasNewTransformers() {
        return true;
    }

    @Override
    default String toCommandString() {
        return "<liquid:" + getName() + ">";
    }
}
