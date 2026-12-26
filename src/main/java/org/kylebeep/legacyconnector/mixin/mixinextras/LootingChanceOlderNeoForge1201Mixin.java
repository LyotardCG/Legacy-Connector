package org.kylebeep.legacyconnector.mixin.mixinextras;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
import org.kylebeep.legacyconnector.v1_20_1.LootingLevels1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** NeoForge before 21.1.263: 1.20.1 mods' looting listeners for "chance rises with looting" ({@link LootingLevels1201}; does nothing on newer builds). */
@Mixin(LootItemRandomChanceWithEnchantedBonusCondition.class)
public abstract class LootingChanceOlderNeoForge1201Mixin {
    @Shadow @Final private Holder<Enchantment> enchantment;

    @ModifyVariable(method = "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z", at = @At(value = "STORE", ordinal = 0), ordinal = 0, require = 0)
    private int legacyconnector$askLooting(int level, LootContext context) {
        return LootingLevels1201.level(this.enchantment, level, context);
    }
}
