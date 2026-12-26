package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EnchantmentGetters1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The efficiency 1.12.2 mods' hooks on {@code EnchantmentHelper.getEfficiencyModifier} give a player ({@code EnchantmentGetters1122}). */
@Mixin(Player.class)
public abstract class PlayerEfficiencyGetter1122Mixin {
    @WrapOperation(method = "getDigSpeed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"), require = 0)
    private double legacyconnector$hookedEfficiency(Player player, Holder<Attribute> attribute, Operation<Double> original) {
        double value = original.call(player, attribute);
        return attribute == Attributes.MINING_EFFICIENCY && LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.efficiency(player, value) : value;
    }
}
