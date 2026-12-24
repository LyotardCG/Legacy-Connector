package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.kylepitcock.legacyconnector.v1_20_1.LegacyQueries1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Calls the put-back 1.20.1 {@code ArmorTrim.appendUpgradeHoverText} ({@code ArmorTrimUpgradeHoverLegacy1201Mixin}) where 1.20.1's tooltip called it:
 * right after the trim's lines (1.21.1: the TRIM component's {@code addToTooltip}, the second component asked), for a stack that carries data of its
 * own (1.20.1: a tag) and a player. Only 1.20.1 mods' injections into it add lines.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackUpgradeHoverLegacy1201Mixin {
    @Inject(method = "getTooltipLines", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/Item$TooltipContext;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V", ordinal = 1, shift = At.Shift.AFTER))
    private void legacyconnector$upgradeHoverText(Item.TooltipContext context, Player player, TooltipFlag flag, CallbackInfoReturnable<List<Component>> cir,
            @Local List<Component> lines) {
        ItemStack stack = (ItemStack) (Object) this;
        if (player != null && !stack.getComponentsPatch().isEmpty()) LegacyQueries1201.upgradeHoverText(stack, player.level().registryAccess(), lines);
    }
}
