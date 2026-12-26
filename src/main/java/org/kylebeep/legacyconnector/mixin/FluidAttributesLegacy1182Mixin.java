package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.material.Fluid;
import org.kylebeep.legacyconnector.v1_18_2.fluids.FluidAttributes1182;
import org.kylebeep.legacyconnector.v1_18_2.fluids.FluidAttributesHolder1182;
import org.kylebeep.legacyconnector.v1_18_2.fluids.Fluids1182;
import org.spongepowered.asm.mixin.Mixin;

/** Forge 36 to 40's {@code Fluid.getAttributes()}, put back so hooks of it have a target ({@code E} row of {@code mixin-targets.tsv}). */
@Mixin(value = Fluid.class, priority = 100)
public abstract class FluidAttributesLegacy1182Mixin implements FluidAttributesHolder1182 {
    @Override
    public FluidAttributes1182 getAttributes() {
        return Fluids1182.ownAttributes((Fluid) (Object) this);
    }
}
