package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyMobType;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MobTypes1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The wither does not hunt undead and is not hurt by them, legacy mods' undead included as up to 1.20.1; 1.21.1 asks the tag {@code wither_friends}. */
@Mixin(WitherBoss.class)
public abstract class WitherBossLegacyFriends1201Mixin {
    @WrapOperation(method = "lambda$static$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean legacyconnector$legacyPrey(EntityType<?> type, TagKey<EntityType<?>> tag, Operation<Boolean> original, @Local(argsOnly = true) LivingEntity entity) {
        return original.call(type, tag) || MobTypes1201.is(entity, LegacyMobType.UNDEAD);
    }

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean legacyconnector$legacyAttacker(EntityType<?> type, TagKey<EntityType<?>> tag, Operation<Boolean> original, @Local(argsOnly = true) DamageSource source) {
        return original.call(type, tag) || MobTypes1201.witherFriend(source.getEntity());
    }
}
