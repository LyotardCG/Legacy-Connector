package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Writes {@code DustParticleOptions.color} for {@code Round6Compat.setDustColor}: 1.20.1 kept the colour in a common base class whose field mods replace. */
@Mixin(DustParticleOptions.class)
public interface DustParticleOptionsColorAccess {
    @Mutable
    @Accessor("color")
    void legacyconnector$setColor(Vector3f color);
}
