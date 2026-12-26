package org.kylebeep.legacyconnector.mixinplugin.late.replaced.mod;

import org.kylebeep.legacyconnector.mixinplugin.late.replaced.Targets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(value = Targets.Same.class, priority = 1000)
public abstract class SameOverwrite {
    /** @author test @reason the hook's place is still there */
    @Overwrite
    public int absorb(int a) {
        return Targets.armor(a) + 100;
    }
}
