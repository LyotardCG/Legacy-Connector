package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1 form: the enchanting table's candidates and the compatibility filter. The creature-damage and protection sites live in
 * {@link AttackEnchantHookMixin} (1.20.1 adds those bonuses in the attack itself, not in EnchantmentHelper).
 */
@CoremodHook
@Mixin(value = EnchantmentHelper.class, priority = 1100)
public abstract class EnchantmentHelperGame1122Mixin {
    @WrapMethod(method = "getAvailableEnchantmentResults", require = 0)
    private static List<EnchantmentInstance> legacyconnector$coremodTableCandidates(int level, ItemStack stack, boolean treasure,
            Operation<List<EnchantmentInstance>> original) {
        if (!CoremodSitesGame1122.TABLE_CANDIDATES.listed()) return original.call(level, stack, treasure);
        // the enchantments the game itself would weigh (1.20.1 has no list argument: it walks the registry)
        List<Holder<Enchantment>> offered = BuiltInRegistries.ENCHANTMENT.stream()
                .filter(e -> (!e.isTreasureOnly() || treasure) && e.isDiscoverable() && (stack.is(net.minecraft.world.item.Items.BOOK) || e.canApplyAtEnchantingTable(stack)))
                .map(BuiltInRegistries.ENCHANTMENT::wrapAsHolder).toList();
        List<EnchantmentInstance> answer = CoremodSitesGame1122.tableCandidates(level, stack, offered);
        return answer != null ? answer : original.call(level, stack, treasure);
    }

    @Inject(method = "filterCompatibleEnchantments", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$coremodRemoveIncompatible(List<EnchantmentInstance> list, EnchantmentInstance chosen, CallbackInfo ci) {
        if (CoremodSitesGame1122.REMOVE_INCOMPATIBLE.listed() && CoremodSitesGame1122.removeIncompatible(list, chosen)) ci.cancel();
    }
}
