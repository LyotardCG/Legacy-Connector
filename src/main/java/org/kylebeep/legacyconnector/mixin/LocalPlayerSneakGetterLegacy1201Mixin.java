package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.kylebeep.legacyconnector.v1_20_1.EnchantmentQueries1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The sneaking speed as 1.19 to 1.20.1 mods' hooks on {@code EnchantmentHelper.getSneakingSpeedBonus} answer it ({@code EnchantmentQueries1201}). */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSneakGetterLegacy1201Mixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"), require = 0)
    private double legacyconnector$hookedSneaking(LocalPlayer player, Holder<Attribute> attribute, Operation<Double> original) {
        double value = EnchantmentQueries1201.attribute(player, attribute, original.call(player, attribute));
        return attribute == Attributes.SNEAKING_SPEED ? EnchantmentQueries1201.sneaking(player, value) : value;
    }
}
