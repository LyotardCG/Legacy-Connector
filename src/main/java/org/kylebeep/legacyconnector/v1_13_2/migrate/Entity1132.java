package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.core.LegacyEntitySizes;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HolderCompat;

/** Entity, attribute and effect members of 1.13.2 (forward stage Y0). */
public final class Entity1132 {
    private Entity1132() {}

    /** Forge 25's {@code builder.tracker(range, updateFrequency, sendVelocityUpdates)}; the range was in blocks, now it is in chunks. */
    public static EntityType.Builder<?> tracker(EntityType.Builder<?> builder, int range, int updateFrequency, boolean velocityUpdates) {
        return builder.clientTrackingRange(Math.max(1, (range + 15) / 16)).updateInterval(updateFrequency).setShouldReceiveVelocityUpdates(velocityUpdates);
    }

    /** Forge 25's {@code ActionResult.newResult(type, value)}. */
    public static net.minecraft.world.InteractionResultHolder<?> newResult(net.minecraft.world.InteractionResult result, Object value) {
        return new net.minecraft.world.InteractionResultHolder<>(result, value);
    }

    // ------------------------------------------------------------------ motionX/Y/Z (one vector since 1.14)

    public static double motionX(Entity entity) {
        return entity.getDeltaMovement().x;
    }

    public static double motionY(Entity entity) {
        return entity.getDeltaMovement().y;
    }

    public static double motionZ(Entity entity) {
        return entity.getDeltaMovement().z;
    }

    public static void setMotionX(Entity entity, double x) {
        Vec3 v = entity.getDeltaMovement();
        entity.setDeltaMovement(x, v.y, v.z);
    }

    public static void setMotionY(Entity entity, double y) {
        Vec3 v = entity.getDeltaMovement();
        entity.setDeltaMovement(v.x, y, v.z);
    }

    public static void setMotionZ(Entity entity, double z) {
        Vec3 v = entity.getDeltaMovement();
        entity.setDeltaMovement(v.x, v.y, z);
    }

    // ------------------------------------------------------------------ width and height (the entity type's dimensions since 1.14)

    public static float width(Entity entity) {
        return entity.getBbWidth();
    }

    public static float height(Entity entity) {
        return entity.getBbHeight();
    }

    public static void setWidth(Entity entity, float width) {
        LegacyEntitySizes.setWidth(entity, width);
    }

    public static void setHeight(Entity entity, float height) {
        LegacyEntitySizes.setHeight(entity, height);
    }

    public static void setSize(Entity entity, float width, float height) {
        LegacyEntitySizes.setSize(entity, width, height);
    }

    /** {@code getDistanceSqToCenter(pos)}. */
    public static double distanceToCenterSqr(Entity entity, BlockPos pos) {
        return entity.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    // ------------------------------------------------------------------ entity types, attributes, effects, item damage

    /** {@code EntityType.Builder.create(class, factory)}: 1.13 sorted entities into spawn categories by their class. */
    public static <T extends Entity> EntityType.Builder<T> entityType(Class<? extends T> type, Function<? super Level, ? extends T> factory) {
        return EntityType.Builder.of((made, level) -> factory.apply(level), category(type));
    }

    private static MobCategory category(Class<?> type) {
        if (Enemy.class.isAssignableFrom(type)) return MobCategory.MONSTER;
        if (WaterAnimal.class.isAssignableFrom(type)) return MobCategory.WATER_CREATURE;
        if (AmbientCreature.class.isAssignableFrom(type)) return MobCategory.AMBIENT;
        if (Animal.class.isAssignableFrom(type)) return MobCategory.CREATURE;
        return MobCategory.MISC;
    }

    /** {@code new AttributeModifier(id, name, amount, operation)} with the operation as its number (add, multiply base, multiply total). */
    public static AttributeModifier modifier(UUID id, String name, double amount, int operation) {
        return HolderCompat.newModifier(id, name, amount, AttributeModifier.Operation.values()[operation]);
    }

    /** {@code new AttributeModifier(name, amount, operation)}: its id is random. */
    public static AttributeModifier modifier(String name, double amount, int operation) {
        return org.kylebeep.legacyconnector.v1_15_2.migrate.Modifiers1152.named(name, amount, AttributeModifier.Operation.values()[operation]);
    }

    public static int operation(AttributeModifier modifier) {
        return modifier.operation().ordinal();
    }

    /** {@code IMob.MOB_SELECTOR} and {@code VISIBLE_MOB_SELECTOR}. */
    public static java.util.function.Predicate<Entity> enemies() {
        return entity -> entity instanceof Enemy;
    }

    public static java.util.function.Predicate<Entity> visibleEnemies() {
        return entity -> entity instanceof Enemy && !entity.isInvisible();
    }

    /** {@code new Potion(isBadEffect, color)}. */
    public static MobEffectCategory effectCategory(boolean bad) {
        return bad ? MobEffectCategory.HARMFUL : MobEffectCategory.BENEFICIAL;
    }

    /** {@code stack.damageItem(amount, entity)}: 1.13 played the break effect itself. */
    public static void damageItem(ItemStack stack, int amount, LivingEntity entity) {
        EquipmentSlot slot = EquipmentSlot.MAINHAND;
        for (EquipmentSlot s : EquipmentSlot.values()) {
            if (entity.getItemBySlot(s) == stack) {
                slot = s;
                break;
            }
        }
        stack.hurtAndBreak(amount, entity, slot);
    }
}
