package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.v1_20_1.EnchantmentQueries1201;
import org.kylebeep.legacyconnector.v1_20_1.LegacyQueries1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1's {@code Player.getDigSpeed} skipped the underwater slowdown when {@code EnchantmentHelper.hasAquaAffinity(this)} said so; 1.21.1 multiplies by
 * the submerged mining speed attribute instead. The underwater multiplier asks the put-back {@code hasAquaAffinity} ({@code LegacyQueryMethodsMixin}):
 * when it answers true (a 1.20.1 mod's injection, or the attribute already at full speed) the multiplier is at least 1. Without an injection the answer
 * is true only when the attribute is already 1 or more, so nothing changes.
 */
@Mixin(value = Player.class, priority = 100)
public abstract class PlayerAquaAffinityLegacy1201Mixin {
    @WrapOperation(method = "getDigSpeed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D"), require = 0)
    private double legacyconnector$aquaAffinity(AttributeInstance attribute, Operation<Double> original) {
        double value = EnchantmentQueries1201.attribute((Player) (Object) this, Attributes.SUBMERGED_MINING_SPEED, original.call(attribute));
        return value < 1.0 && LegacyQueries1201.aquaAffinity((Player) (Object) this) ? 1.0 : value;
    }
}
