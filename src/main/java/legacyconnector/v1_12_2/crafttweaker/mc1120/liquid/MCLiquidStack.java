package legacyconnector.v1_12_2.crafttweaker.mc1120.liquid;

import legacyconnector.v1_12_2.crafttweaker.api.item.IIngredient;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemTransformerNew;
import legacyconnector.v1_12_2.crafttweaker.api.liquid.ILiquidDefinition;
import legacyconnector.v1_12_2.crafttweaker.api.liquid.ILiquidStack;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack;

/** CraftTweaker 4's liquid over a Forge fluid stack. */
public class MCLiquidStack implements ILiquidStack {
    private final FluidStack stack;
    private final IItemTransformerNew transformerNew;

    public MCLiquidStack(FluidStack stack) {
        this(stack, null);
    }

    private MCLiquidStack(FluidStack stack, IItemTransformerNew transformerNew) {
        this.stack = stack;
        this.transformerNew = transformerNew;
    }

    private record Definition(Fluid fluid) implements ILiquidDefinition {
        @Override public String getName() { return fluid.getName(); }
        @Override public Object getInternal() { return fluid; }
    }

    @Override public ILiquidDefinition getDefinition() { return new Definition(stack.getFluid()); }
    @Override public Object getInternal() { return stack; }
    @Override public int getAmount() { return stack.amount; }

    @Override
    public ILiquidStack withAmount(int amount) {
        FluidStack other = stack.copy();
        other.amount = amount;
        return new MCLiquidStack(other, transformerNew);
    }

    @Override
    public IIngredient transformNew(IItemTransformerNew transformer) {
        return new MCLiquidStack(stack, transformer);
    }

    @Override
    public IItemStack applyNewTransform(IItemStack item) {
        return transformerNew != null ? transformerNew.transform(item) : ILiquidStack.super.applyNewTransform(item);
    }

    @Override public String toString() { return toCommandString(); }
}
