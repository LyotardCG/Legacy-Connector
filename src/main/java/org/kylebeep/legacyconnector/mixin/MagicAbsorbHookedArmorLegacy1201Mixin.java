package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyArmorAsked;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyEnchantmentViews;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Asks {@link MagicAbsorbArmorLegacy1201Mixin}'s method and counts what mods put into the armour or took out of it. A mixin of its own because of the
 * priority: Mixin stops the game when an injector's priority is not above that of a mod's {@code @Overwrite} of the method ({@code require = 0} does not
 * help), and the method above needs a low one. An overwrite asks its own armour, as it did in 1.20.1: nothing is wrapped there.
 */
@Mixin(value = LivingEntity.class, priority = 1100)
public abstract class MagicAbsorbHookedArmorLegacy1201Mixin {
    @Shadow public abstract Iterable<ItemStack> getArmorSlots();

    @WrapOperation(method = "getDamageAfterMagicAbsorb", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageProtection(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;)F"), require = 0)
    private float legacyconnector$hookedArmor(ServerLevel level, LivingEntity entity, DamageSource source, Operation<Float> original) {
        float points = original.call(level, entity, source);
        Iterable<ItemStack> own = this.getArmorSlots();
        Iterable<ItemStack> asked = ((LegacyArmorAsked) this).lc$legacyArmorSlots();
        return asked == own ? points : LegacyEnchantmentViews.armorProtection(level, entity, source, own, asked, points);
    }
}
