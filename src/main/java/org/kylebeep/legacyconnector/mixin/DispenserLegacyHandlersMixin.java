package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.kylebeep.legacyconnector.v1_6_4.bridge.Dispense164;
import org.kylebeep.legacyconnector.vb1_7_3.ItemEventsB173;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Mods of Beta 1.7.3 and Minecraft 1.0 to 1.4.7 are asked about an item before the dispenser throws it (ModLoader's and FML's patch of the block); see {@link Dispense164} and {@link ItemEventsB173}. */
@Mixin(DispenserBlock.class)
public abstract class DispenserLegacyHandlersMixin {
    @WrapOperation(method = "dispenseFrom", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/dispenser/DispenseItemBehavior;dispense(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"),
            require = 0)
    private ItemStack legacyconnector$askLegacyMods(DispenseItemBehavior behavior, BlockSource source, ItemStack stack, Operation<ItemStack> original) {
        return Dispense164.dispense(source, stack, () -> ItemEventsB173.dispense(source, stack, () -> original.call(behavior, source, stack)));
    }
}
