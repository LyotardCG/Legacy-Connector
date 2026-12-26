package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import org.kylebeep.legacyconnector.v1_20_1.migrate.DamageRules1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The damage type tags 1.20.1 did not have, answered by its rules for the damage of legacy mods ({@link DamageRules1201}). */
@Mixin(DamageSource.class)
public abstract class DamageSourceOldRules1201Mixin {
    @ModifyReturnValue(method = "is(Lnet/minecraft/tags/TagKey;)Z", at = @At("RETURN"))
    private boolean legacyconnector$oldRule(boolean tagged, TagKey<DamageType> tag) {
        return DamageRules1201.is((DamageSource) (Object) this, tag, tagged);
    }
}
