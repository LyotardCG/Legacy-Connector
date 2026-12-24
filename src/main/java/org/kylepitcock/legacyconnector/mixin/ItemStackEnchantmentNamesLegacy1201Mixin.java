package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ApiCompat;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.Round17Compat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1's tooltip listed the enchantments with {@code ItemStack.appendEnchantmentNames(lines, enchantmentTags)} (static); mods change that call's
 * arguments (hide lower levels, add enchantments a tool has built in). 1.21.1 writes the enchantment lines from the component. The call is put back
 * ({@code E} row) and made by {@code lc$enchantmentNames}, where an {@code S} row moves such a mod's injection with its call. At the enchantment lines
 * the tooltip asks it: when what it writes differs from the plain names of the same enchantments (a mod's injection changed them), its lines are the
 * tooltip's; otherwise 1.21.1 writes them as before.
 */
@Mixin(value = ItemStack.class, priority = 100)
public abstract class ItemStackEnchantmentNamesLegacy1201Mixin {
    private static void appendEnchantmentNames(List<Component> lines, ListTag tags) {
        Round17Compat.appendEnchantmentNames(lines, tags);
    }

    private void lc$enchantmentNames(List<Component> lines, ListTag tags) {
        appendEnchantmentNames(lines, tags);
    }

    @WrapOperation(method = "getTooltipLines", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/Item$TooltipContext;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V"),
            require = 0)
    private void legacyconnector$enchantmentNames(ItemStack stack, DataComponentType<?> type, Item.TooltipContext context, Consumer<Component> out,
            TooltipFlag flag, Operation<Void> original) {
        if (type != DataComponents.ENCHANTMENTS) {
            original.call(stack, type, context, out, flag);
            return;
        }
        var enchantments = stack.get(DataComponents.ENCHANTMENTS);
        if (enchantments != null && !enchantments.equals(enchantments.withTooltip(true))) {
            // hidden from the tooltip: nothing to list, as 1.20.1's HideFlags check skipped the call
            original.call(stack, type, context, out, flag);
            return;
        }
        List<Component> legacy = new ArrayList<>();
        List<Component> plain = new ArrayList<>();
        try {
            ListTag tags = ApiCompat.enchantmentTags(stack);
            lc$enchantmentNames(legacy, tags.copy());
            Round17Compat.appendEnchantmentNames(plain, tags);
        } catch (RuntimeException e) {
            original.call(stack, type, context, out, flag);
            return;
        }
        if (legacy.equals(plain)) original.call(stack, type, context, out, flag);
        else legacy.forEach(out);
    }
}
