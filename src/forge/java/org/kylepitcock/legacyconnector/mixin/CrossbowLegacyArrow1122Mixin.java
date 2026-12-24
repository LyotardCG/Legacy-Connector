package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Arrows1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge 1.20.1 form of upstream's ProjectileCrossbowLegacyArrow1122Mixin: a mod's 1.12 arrow fired from a vanilla crossbow (the bow: BowLegacyArrow1122Mixin) is the one the mod's
 * {@code ItemArrow.createArrow} makes. The weapon applies its own enchantments afterwards, so none is passed.
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowLegacyArrow1122Mixin {
    @WrapOperation(method = "getArrow", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ArrowItem;createArrow(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"))
    private static AbstractArrow legacyconnector$legacyArrow(ArrowItem item, Level level, ItemStack ammo, LivingEntity shooter, Operation<AbstractArrow> original) {
        return Arrows1122.create(level, shooter, ItemStack.EMPTY, ammo, false) instanceof AbstractArrow arrow ? arrow : original.call(item, level, ammo, shooter);
    }
}
