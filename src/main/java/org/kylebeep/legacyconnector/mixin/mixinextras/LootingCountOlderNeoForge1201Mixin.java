package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import org.kylebeep.legacyconnector.v1_20_1.LootingLevels1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge before 21.1.263: 1.20.1 mods' looting listeners for "looting adds N items" ({@link LootingLevels1201}; does nothing on newer builds). */
@Mixin(EnchantedCountIncreaseFunction.class)
public abstract class LootingCountOlderNeoForge1201Mixin {
    @Shadow @Final private Holder<Enchantment> enchantment;
    @Shadow @Final private NumberProvider value;
    @Shadow @Final private int limit;

    @ModifyExpressionValue(method = "run(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/storage/loot/LootContext;)Lnet/minecraft/world/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/LivingEntity;)I"),
            require = 0)
    private int legacyconnector$askLooting(int level, ItemStack stack, LootContext context) {
        return LootingLevels1201.level(this.enchantment, level, context);
    }

    /** Without a living attacker vanilla skips the function; newer builds (and Forge 1.20.1) still ask, with level 0. */
    @Inject(method = "run(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/storage/loot/LootContext;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), require = 0)
    private void legacyconnector$askLootingWithoutAttacker(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        if (!LootingLevels1201.active() || context.getParamOrNull(LootContextParams.ATTACKING_ENTITY) instanceof LivingEntity) return;
        int level = LootingLevels1201.level(this.enchantment, 0, context);
        if (level == 0) return;
        stack.grow(Math.round(level * this.value.getFloat(context)));
        if (this.limit > 0) stack.limitSize(this.limit);
    }
}
