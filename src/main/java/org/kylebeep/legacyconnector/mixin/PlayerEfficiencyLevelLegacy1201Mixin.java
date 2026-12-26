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

/** The efficiency level a mod's hook gives a player ({@link EnchantmentQueries1201}); 1.20.1 counted it only with something in the hand. */
@Mixin(Player.class)
public abstract class PlayerEfficiencyLevelLegacy1201Mixin {
    @WrapOperation(method = "getDigSpeed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"), require = 0)
    private double legacyconnector$hookedEfficiencyLevel(Player player, Holder<Attribute> attribute, Operation<Double> original) {
        double value = original.call(player, attribute);
        return attribute == Attributes.MINING_EFFICIENCY && player.getMainHandItem().isEmpty() ? value : EnchantmentQueries1201.attribute(player, attribute, value);
    }
}
