package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPotionUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.20.1 coloured potion items by {@code PotionUtils.getColor(stack)}, which mods hook. Client list. */
@Mixin(ItemColors.class)
public abstract class ItemColorsPotionLegacy1201Mixin {
    @ModifyExpressionValue(method = "lambda$createDefault$4", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/alchemy/PotionContents;getColor()I"), require = 0)
    private static int legacyconnector$potionColor(int color, @Local(argsOnly = true) ItemStack stack) {
        return LegacyPotionUtils.legacyColor(stack, color);
    }
}
