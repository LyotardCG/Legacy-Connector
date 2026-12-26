package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.kylebeep.legacyconnector.v1_20_1.EnchantmentQueries1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where 1.20.1 asked an entity's enchantment level and 1.21.1 reads an attribute: the level a mod's hook gives counts ({@link EnchantmentQueries1201}). */
@Mixin(LivingEntity.class)
public abstract class LivingEnchantmentLevelsLegacy1201Mixin {
    @WrapOperation(method = {"travel", "igniteForTicks"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"), require = 0)
    private double legacyconnector$hookedLevelAttribute(LivingEntity self, Holder<Attribute> attribute, Operation<Double> original) {
        return EnchantmentQueries1201.attribute(self, attribute, original.call(self, attribute));
    }

    /** {@code decreaseAirSupply} reads the oxygen bonus alone. */
    @WrapOperation(method = "decreaseAirSupply", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D"), require = 0)
    private double legacyconnector$hookedRespiration(AttributeInstance instance, Operation<Double> original) {
        return EnchantmentQueries1201.attribute((LivingEntity) (Object) this, Attributes.OXYGEN_BONUS, original.call(instance));
    }

    @ModifyReturnValue(method = "getKnockback", at = @At("RETURN"), require = 0)
    private float legacyconnector$hookedKnockbackLevel(float knockback, Entity target, DamageSource source) {
        return EnchantmentQueries1201.knockback((LivingEntity) (Object) this, knockback);
    }

    @Inject(method = "onChangedBlock", at = @At("TAIL"), require = 0)
    private void legacyconnector$hookedBlockEnchantments(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        EnchantmentQueries1201.changedBlock(level, (LivingEntity) (Object) this);
    }
}
