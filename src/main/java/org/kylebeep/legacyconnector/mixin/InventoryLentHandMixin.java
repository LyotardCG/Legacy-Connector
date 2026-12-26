package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_12_2.entity.LentHand;
import org.spongepowered.asm.mixin.Mixin;

/** Items given to a player whose hand is lent for a click ({@link LentHand}) do not take the place of the stack held. Nothing changes without such a click. */
@Mixin(Inventory.class)
public abstract class InventoryLentHandMixin {
    @WrapMethod(method = "add(ILnet/minecraft/world/item/ItemStack;)Z")
    private boolean legacyconnector$addBesideHeld(int slot, ItemStack stack, Operation<Boolean> original) {
        // a slot the caller chose is that slot
        return slot >= 0 ? original.call(slot, stack) : LentHand.withHeld((Inventory) (Object) this, () -> original.call(slot, stack));
    }

    @WrapMethod(method = "placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;Z)V")
    private void legacyconnector$placeBesideHeld(ItemStack stack, boolean sendPacket, Operation<Void> original) {
        LentHand.withHeld((Inventory) (Object) this, () -> original.call(stack, sendPacket));
    }

    @WrapMethod(method = "getFreeSlot()I")
    private int legacyconnector$freeBesideHeld(Operation<Integer> original) {
        return LentHand.withHeld((Inventory) (Object) this, original::call);
    }
}
