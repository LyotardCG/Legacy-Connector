package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.v1_20_1.EnchantmentQueries1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The sweep's share of a hit as 1.20.1 mods' hooks on {@code EnchantmentHelper.getSweepingDamageRatio} answer it ({@code EnchantmentQueries1201}). */
@Mixin(Player.class)
public abstract class PlayerSweepGetterLegacy1201Mixin {
    @WrapOperation(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"), require = 0)
    private double legacyconnector$hookedSweep(Player player, Holder<Attribute> attribute, Operation<Double> original) {
        double value = EnchantmentQueries1201.attribute(player, attribute, original.call(player, attribute));
        return attribute == Attributes.SWEEPING_DAMAGE_RATIO ? EnchantmentQueries1201.sweeping(player, value) : value;
    }
}
