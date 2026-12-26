package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_19_2.migrate.SlotInitialize1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A menu's first contents go to a hosted slot's own 1.19.2 {@code initialize(stack)}, where it has one ({@link SlotInitialize1192}). */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuSlotInitialize1192Mixin {
    @WrapOperation(method = "initializeContents", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;set(Lnet/minecraft/world/item/ItemStack;)V"))
    private void legacyconnector$initialize1192(Slot slot, ItemStack stack, Operation<Void> original) {
        if ((Object) slot instanceof SlotInitialize1192 own) own.initialize(stack);
        else original.call(slot, stack);
    }
}
