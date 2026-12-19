package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** 1.20.1 form of EnchantLevelHookMixin's durability site: the legacy hook decides how many points unbreaking spares, then the game's own roll is skipped. */
@CoremodHook
@Mixin(ItemStack.class)
public abstract class ItemStackSparesDamageHookMixin {
    private static final ThreadLocal<Boolean> legacyconnector$answered = ThreadLocal.withInitial(() -> false);

    @ModifyVariable(method = "hurt(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private int legacyconnector$coremodDurability(int damage, @Local(argsOnly = true) ServerPlayer player) {
        legacyconnector$answered.set(false);
        if (player == null || !CoremodSitesWorld.SPARES_DAMAGE.listed()) return damage;
        int left = CoremodSitesWorld.sparedDamage(player.serverLevel(), (ItemStack) (Object) this, damage);
        if (left < 0) return damage;
        legacyconnector$answered.set(true);
        return left;
    }

    @WrapOperation(method = "hurt(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/DigDurabilityEnchantment;shouldIgnoreDurabilityDrop(Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/util/RandomSource;)Z"),
            require = 0)
    private boolean legacyconnector$coremodSkipRoll(ItemStack stack, int level, RandomSource random, Operation<Boolean> original) {
        return !legacyconnector$answered.get() && original.call(stack, level, random);
    }
}
