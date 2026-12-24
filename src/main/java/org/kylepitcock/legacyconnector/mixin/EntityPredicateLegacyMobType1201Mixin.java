package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.EntityTypePredicate;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.kylepitcock.legacyconnector.v1_20_1.LegacyQueries1201;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyMobType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1's Smite and Bane of Arthropods added damage when {@code getMobType()} answered undead or arthropod; 1.21.1's enchantments test the entity
 * type tags {@code sensitive_to_smite} and {@code sensitive_to_bane_of_arthropods} through an entity predicate. When such a tag predicate fails for an
 * entity whose put-back {@code getMobType()} answers that type ({@code LivingEntityMobTypeLegacy1201Mixin}: a 1.20.1 mod's injection, such as an
 * undeath effect), it passes. Other predicates, and entities without such an answer, are unchanged.
 */
@Mixin(value = EntityPredicate.class, priority = 100)
public abstract class EntityPredicateLegacyMobType1201Mixin {
    @WrapOperation(method = "matches(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/EntityTypePredicate;matches(Lnet/minecraft/world/entity/EntityType;)Z"),
            require = 0)
    private boolean legacyconnector$legacyMobType(EntityTypePredicate predicate, EntityType<?> type, Operation<Boolean> original,
            @Local(argsOnly = true) Entity entity) {
        if (original.call(predicate, type)) return true;
        if (!(entity instanceof LivingEntity living)) return false;
        var tag = predicate.types().unwrapKey().orElse(null);
        if (tag == null) return false;
        LegacyMobType wanted = tag.equals(EntityTypeTags.SENSITIVE_TO_SMITE) ? LegacyMobType.UNDEAD
                : tag.equals(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS) ? LegacyMobType.ARTHROPOD : null;
        return wanted != null && LegacyQueries1201.legacyMobType(living) == wanted;
    }
}
