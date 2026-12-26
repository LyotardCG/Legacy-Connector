package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.14 and 1.15 mods set the damage source of an explosion they made. */
@Mixin(Explosion.class)
public interface ExplosionSourceAccess1152 {
    @Mutable
    @Accessor("damageSource")
    void legacyconnector$setDamageSource(DamageSource source);
}
