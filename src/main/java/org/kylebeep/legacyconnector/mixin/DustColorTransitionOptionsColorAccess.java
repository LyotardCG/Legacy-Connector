package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.particles.DustColorTransitionOptions;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Writes {@code DustColorTransitionOptions.fromColor} for {@code Round6Compat.setDustColor}: 1.20.1 kept the colour in a common base class whose field mods replace. */
@Mixin(DustColorTransitionOptions.class)
public interface DustColorTransitionOptionsColorAccess {
    @Mutable
    @Accessor("fromColor")
    void legacyconnector$setFromColor(Vector3f color);
}
