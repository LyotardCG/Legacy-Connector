package org.kylepitcock.legacyconnector.v1_18_2.fluids;

/**
 * Marks a hosted 1.18.2 fluid class that overrides Forge 40's {@code Fluid.createAttributes()} (the loader adds the interface and a
 * {@code getFluidType()} that asks {@link Fluids1182#fluidType(Object)}, table {@code forward/1.18.2/mc-bridges.tsv}).
 */
public interface AttributesFluid1182 {
    FluidAttributes1182 createAttributes();
}
