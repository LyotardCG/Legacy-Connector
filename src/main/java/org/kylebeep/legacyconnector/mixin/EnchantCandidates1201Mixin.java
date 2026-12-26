package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.kylebeep.legacyconnector.v1_20_1.migrate.EnchantCandidates1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Keeps the candidates of both methods for the hooks of old mods that ask for 1.20.1's treasure flag ({@link EnchantCandidates1201}). Priority above
 * mods', as {@link EnchantmentViewsTable1201Mixin}: some overwrite these methods, and the wrapper then wraps their body.
 */
@Mixin(value = EnchantmentHelper.class, priority = 10000)
public abstract class EnchantCandidates1201Mixin {
    @WrapMethod(method = "selectEnchantment", require = 0)
    private static List<EnchantmentInstance> legacyconnector$selectCandidates(RandomSource random, ItemStack stack, int level,
            Stream<Holder<Enchantment>> possible, Operation<List<EnchantmentInstance>> original) {
        return EnchantCandidates1201.with(possible, fresh -> original.call(random, stack, level, fresh));
    }

    @WrapMethod(method = "getAvailableEnchantmentResults", require = 0)
    private static List<EnchantmentInstance> legacyconnector$tableCandidates(int level, ItemStack stack, Stream<Holder<Enchantment>> possible,
            Operation<List<EnchantmentInstance>> original) {
        return EnchantCandidates1201.with(possible, fresh -> original.call(level, stack, fresh));
    }
}
