package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * NeoForge puts the held stack's components from before {@code useOn} back on it for its placement events. A modern stack never changes its item, a
 * legacy one does ({@code ItemStack.setItem} on the held stack in {@code onItemUse}): the old item's defaults (its stack size of 64) then stayed on the
 * new item. A stack that became another item keeps what the mod gave it.
 */
@Mixin(CommonHooks.class)
public abstract class PlacedStackNewItemMixin {
    @WrapWithCondition(method = "onPlaceItemIntoWorld",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;applyComponents(Lnet/minecraft/core/component/DataComponentMap;)V"), require = 0)
    private static boolean legacyconnector$sameItem(ItemStack stack, DataComponentMap components, @Local Item before) {
        return stack.getItem() == before || stack.isEmpty();
    }
}
