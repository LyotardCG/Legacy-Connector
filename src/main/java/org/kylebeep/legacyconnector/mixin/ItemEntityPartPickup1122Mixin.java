package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Pickups1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.12.2 reported a pickup of which only a part found room; the game ends such a pickup without an event. A no-op without a 1.12.2 listener. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityPartPickup1122Mixin {
    @WrapOperation(method = "playerTouch", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean legacyconnector$partPickedUp(Inventory inventory, ItemStack stack, Operation<Boolean> original) {
        ItemStack before = stack.copy();
        boolean whole = original.call(inventory, stack);
        if (!whole && stack.getCount() < before.getCount()) Pickups1122.partly(inventory.player, (ItemEntity) (Object) this, before);
        return whole;
    }
}
