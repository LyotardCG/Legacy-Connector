package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook sites (generic, {@code CoremodSitesGame1122.ANVIL_FITS/ANVIL_COMPATIBLE/ANVIL_LEVEL}): 1.12.2 coremods answered, in
 * {@code ContainerRepair.updateRepairOutput}, whether an enchantment of the right input fits the left item, whether two enchantments combine, and the level
 * the result gets (in place of the cap at the maximum level). The same rules of {@code AnvilMenu.createResult}. A no-op without such hooks.
 */
@CoremodHook
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuGame1122Mixin {
    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;canEnchant(Lnet/minecraft/world/item/ItemStack;)Z"), require = 0)
    private boolean legacyconnector$coremodAnvilFits(Enchantment enchantment, ItemStack stack, Operation<Boolean> original) {
        boolean value = original.call(enchantment, stack);
        return CoremodSitesGame1122.ANVIL_FITS.listed() ? CoremodSitesGame1122.anvilFits(net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.wrapAsHolder(enchantment), stack, value) : value;
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;isCompatibleWith(Lnet/minecraft/world/item/enchantment/Enchantment;)Z"), require = 0)
    private boolean legacyconnector$coremodAnvilCompatible(Enchantment added, Enchantment onItem, Operation<Boolean> original) {
        boolean value = original.call(added, onItem);
        return CoremodSitesGame1122.ANVIL_COMPATIBLE.listed() ? CoremodSitesGame1122.anvilCompatible(net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.wrapAsHolder(onItem),
                net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.wrapAsHolder(added), value) : value;
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"), require = 0)
    private int legacyconnector$coremodAnvilLevelCap(Enchantment enchantment, Operation<Integer> original) {
        int value = original.call(enchantment);
        return CoremodSitesGame1122.ANVIL_LEVEL.listed() ? CoremodSitesGame1122.anvilCap(value) : value;
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object legacyconnector$coremodAnvilLevel(Map<Object, Object> enchantments, Object enchantment, Object level, Operation<Object> original) {
        return original.call(enchantments, enchantment, CoremodSitesGame1122.ANVIL_LEVEL.listed() && enchantment instanceof Enchantment e && level instanceof Integer n
                ? (Object) CoremodSitesGame1122.anvilLevel(net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.wrapAsHolder(e), n) : level);
    }
}
