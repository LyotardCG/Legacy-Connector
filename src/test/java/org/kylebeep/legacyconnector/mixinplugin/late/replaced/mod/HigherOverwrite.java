package org.kylebeep.legacyconnector.mixinplugin.late.replaced.mod;

import org.kylebeep.legacyconnector.mixinplugin.late.replaced.Targets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(value = Targets.Higher.class, priority = 2000)
public abstract class HigherOverwrite {
    /** @author test @reason a body of its own, without the hook's place */
    @Overwrite
    public int absorb(int a) {
        return a + 200;
    }
}
