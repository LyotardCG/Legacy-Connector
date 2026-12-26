package org.kylebeep.legacyconnector.mixinplugin.late.replaced.mod;

import org.kylebeep.legacyconnector.mixinplugin.late.replaced.Targets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(value = Targets.Broken.class, priority = 1000)
public abstract class BrokenOverwrite {
    /** @author test @reason raises the numbers of a class that fails */
    @Overwrite
    public int absorb(int a) {
        return Targets.armor(a) + 100;
    }
}
