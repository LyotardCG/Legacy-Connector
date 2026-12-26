package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook site (generic, {@code CoremodSites1122.SMELT_RESULT}): 1.12.2 coremods put a hook after {@code TileEntityFurnace.smeltItem} looked up the
 * recipe's result; the hook answers the stack the furnace makes. A no-op without such a hook.
 */
@CoremodHook
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceResultHookMixin {
    @WrapOperation(method = "burn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/Recipe;assemble(Lnet/minecraft/world/Container;Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/world/item/ItemStack;"),
            require = 0)
    private ItemStack legacyconnector$coremodSmeltResult(net.minecraft.world.item.crafting.Recipe<?> recipe, net.minecraft.world.Container input,
            net.minecraft.core.RegistryAccess registries, Operation<ItemStack> original) {
        ItemStack result = original.call(recipe, input, registries);
        return CoremodSites1122.SMELT_RESULT.listed() ? CoremodSites1122.smeltResult(input.getItem(0), result) : result;
    }
}
