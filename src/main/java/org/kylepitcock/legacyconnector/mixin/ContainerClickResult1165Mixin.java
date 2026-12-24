package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.ClickResult1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The shift click loop of {@code doClick} ({@code while (!moved.isEmpty() && ItemStack.isSameItem(slot.getItem(), moved))}): 1.16's loop body kept a
 * copy of the moved stack as {@code slotClick}'s result, which {@link ClickResult1165} answers to a 1.16 mod's click call.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class ContainerClickResult1165Mixin {
    @WrapOperation(method = "doClick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isSameItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"), require = 0)
    private boolean legacyconnector$recordQuickMove(ItemStack inSlot, ItemStack moved, Operation<Boolean> original) {
        boolean same = original.call(inSlot, moved);
        if (same) ClickResult1165.quickMoved(moved);
        return same;
    }
}
