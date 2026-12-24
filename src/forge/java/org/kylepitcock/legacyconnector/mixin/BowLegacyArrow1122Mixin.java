package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Arrows1122;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A mod's 1.12 arrow fired from a vanilla bow is the one its {@code ItemArrow.createArrow} makes (the bow applies its own enchantments after), and a mod's 1.12 arrow decides whether a bow uses it up ({@code ItemArrow.isInfinite}), where 1.20.1 asks its own ArrowItem. */
@Mixin(BowItem.class)
public abstract class BowLegacyArrow1122Mixin {
    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ArrowItem;createArrow(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"))
    private AbstractArrow legacyconnector$legacyArrow(ArrowItem item, Level level, ItemStack ammo, LivingEntity shooter, Operation<AbstractArrow> original) {
        return Arrows1122.create(level, shooter, ItemStack.EMPTY, ammo, false) instanceof AbstractArrow arrow ? arrow : original.call(item, level, ammo, shooter);
    }

    @ModifyExpressionValue(method = "releaseUsing", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Abilities;instabuild:Z",
            opcode = Opcodes.GETFIELD, ordinal = 1))
    private boolean legacyconnector$legacyInfinite(boolean original, @Local(argsOnly = true) ItemStack bow, @Local(argsOnly = true) LivingEntity shooter,
            @Local(ordinal = 1) ItemStack ammo) {
        return original || Arrows1122.infinite(ammo, bow, shooter);
    }
}
