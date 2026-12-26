package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.DamageRules1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MobTypes1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;

/** Two rules of {@code LivingEntity} that changed for legacy mods' mobs and items: the drag of a flying animal, and what blocks when it is held up. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityOldMovement1201Mixin {
    @Shadow protected ItemStack useItem;

    /**
     * Up to 1.20.1 {@code travel} multiplied the vertical speed by 0.98 for every mob; 1.21.1 takes the horizontal drag for a {@code FlyingAnimal} (0.91 in the
     * air). A legacy mod's bird keeps the drag its flight was made for. The first of the two tests in {@code travel}; the second is the wing animation's.
     */
    @WrapOperation(method = "travel", constant = @Constant(classValue = FlyingAnimal.class, ordinal = 0))
    private boolean legacyconnector$flyingDrag(Object self, Operation<Boolean> original) {
        return original.call(self) && !MobTypes1201.ofLegacyMod((LivingEntity) self);
    }

    @ModifyExpressionValue(method = "isBlocking", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;canPerformAction(Lnet/neoforged/neoforge/common/ItemAbility;)Z"))
    private boolean legacyconnector$blockAnimation(boolean shield) {
        return shield || DamageRules1201.blocksByAnimation(useItem);
    }
}
