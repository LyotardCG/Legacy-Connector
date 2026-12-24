package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.TippedArrowItem;
import net.minecraft.world.item.alchemy.PotionContents;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyPotionUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1 (and 1.19.2) potion items wrote their tooltip through {@code PotionUtils.addPotionTooltip(stack, lines, factor)}, which mods hook (the attribute
 * lines' formatting, hiding them). The layer's stand-in {@link LegacyPotionUtils} keeps that method with its old body, so their mixins apply to it; when
 * one does, the potion items' tooltips go through it, as they did (1.0, splash included; lingering 0.25; tipped arrows 0.125). Otherwise 1.21.1's
 * {@code PotionContents.addPotionTooltip} runs unchanged.
 */
@Mixin({PotionItem.class, LingeringPotionItem.class, TippedArrowItem.class})
public abstract class PotionTooltipLegacy1201Mixin {
    @WrapOperation(method = "appendHoverText", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/alchemy/PotionContents;addPotionTooltip(Ljava/util/function/Consumer;FF)V"))
    private void legacyconnector$legacyPotionTooltip(PotionContents contents, Consumer<Component> out, float durationFactor, float tickRate,
                                                     Operation<Void> original, @Local(argsOnly = true) ItemStack stack) {
        if (!LegacyPotionUtils.legacyTooltip(stack, out, durationFactor, tickRate)) original.call(contents, out, durationFactor, tickRate);
    }
}
