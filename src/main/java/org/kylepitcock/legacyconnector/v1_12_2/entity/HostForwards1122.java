package org.kylepitcock.legacyconnector.v1_12_2.entity;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/**
 * Methods of a 1.12.2 entity that the game asked it and that the hosts forward when the mod's class declares them: being added to and
 * removed from the world, taking, adding and removing riders, riders interacting and being thrown off under water, invulnerability to a
 * damage source and a living entity's blocked movement. A null answer means "not overridden": the host keeps the modern behaviour. Adding and
 * removing riders call back into the modern method from the legacy default; the guards send that call to the modern one.
 */
public final class HostForwards1122 {
    private static final ThreadLocal<Boolean> IN_ADD = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Boolean> IN_REMOVE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private HostForwards1122() {}

    private static boolean declares(Entity legacy, String name, Class<?>... params) {
        return legacy != null && Hosts1122.overrides(legacy.getClass(), name, params);
    }

    private static Object run(Entity legacy, String what, java.util.function.Supplier<Object> call) {
        try {
            return call.get();
        } catch (RuntimeException | LinkageError e) {
            Hosts1122.failed(legacy.getClass(), what, e);
            return null;
        }
    }

    /** Forge 1.12.2's {@code onAddedToWorld}, after the modern entity joined its level. */
    public static void added(Entity legacy) {
        if (declares(legacy, "onAddedToWorld")) run(legacy, "onAddedToWorld", () -> {
            legacy.onAddedToWorld();
            return null;
        });
    }

    /** Forge 1.12.2's {@code onRemovedFromWorld}, after the modern entity left its level. */
    public static void removed(Entity legacy) {
        if (declares(legacy, "onRemovedFromWorld")) run(legacy, "onRemovedFromWorld", () -> {
            legacy.onRemovedFromWorld();
            return null;
        });
    }

    /** {@code canFitPassenger}: how many riders the entity takes (a two-seat vehicle). */
    public static Boolean canFit(Entity legacy, net.minecraft.world.entity.Entity passenger) {
        if (!declares(legacy, "canFitPassenger", Entity.class)) return null;
        Entity rider = EntityBridge1122.wrap(passenger);
        return rider == null ? null : (Boolean) run(legacy, "canFitPassenger", () -> legacy.mcc$canFitPassenger(rider));
    }

    /** {@code addPassenger}: true when the mod's method took the rider (its default adds it through the modern method). */
    public static boolean addPassenger(Entity legacy, net.minecraft.world.entity.Entity passenger) {
        if (IN_ADD.get() || !declares(legacy, "addPassenger", Entity.class)) return false;
        Entity rider = EntityBridge1122.wrap(passenger);
        if (rider == null) return false;
        IN_ADD.set(Boolean.TRUE);
        try {
            return run(legacy, "addPassenger", () -> {
                legacy.mcc$addPassenger(rider);
                return Boolean.TRUE;
            }) != null;
        } finally {
            IN_ADD.set(Boolean.FALSE);
        }
    }

    /** {@code removePassenger}: true when the mod's method handled it. */
    public static boolean removePassenger(Entity legacy, net.minecraft.world.entity.Entity passenger) {
        if (IN_REMOVE.get() || !declares(legacy, "removePassenger", Entity.class)) return false;
        Entity rider = EntityBridge1122.wrap(passenger);
        if (rider == null) return false;
        IN_REMOVE.set(Boolean.TRUE);
        try {
            return run(legacy, "removePassenger", () -> {
                legacy.mcc$removePassenger(rider);
                return Boolean.TRUE;
            }) != null;
        } finally {
            IN_REMOVE.set(Boolean.FALSE);
        }
    }

    /** Whether the modern removePassenger runs because the mod's own method called its default. */
    public static boolean removing() {
        return IN_REMOVE.get();
    }

    /** Forge's {@code canRiderInteract}: a rider may hit and use things around it. */
    public static Boolean riderInteract(Entity legacy) {
        return declares(legacy, "canRiderInteract") ? (Boolean) run(legacy, "canRiderInteract", legacy::canRiderInteract) : null;
    }

    /** {@code shouldDismountInWater(rider)}: whether the rider is thrown off under water. */
    public static Boolean dismountsUnderwater(Entity legacy, net.minecraft.world.entity.Entity passenger) {
        if (!declares(legacy, "shouldDismountInWater", Entity.class)) return null;
        Entity rider = passenger == null ? null : EntityBridge1122.wrap(passenger);
        return (Boolean) run(legacy, "shouldDismountInWater", () -> legacy.mcc$shouldDismountInWater(rider));
    }

    /** {@code isEntityInvulnerable(source)}. */
    public static boolean invulnerable(Entity legacy, net.minecraft.world.damagesource.DamageSource source) {
        if (!declares(legacy, "isEntityInvulnerable", legacyconnector.v1_12_2.net.minecraft.util.DamageSource.class)) return false;
        var legacySource = legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of(source);
        return legacySource != null && Boolean.TRUE.equals(run(legacy, "isEntityInvulnerable", () -> legacy.isEntityInvulnerable(legacySource)));
    }

    /** {@code isMovementBlocked} of a living entity (growing, stuck, ridden). */
    public static Boolean movementBlocked(Entity legacy) {
        if (!(legacy instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase living) || !declares(legacy, "isMovementBlocked")) return null;
        return (Boolean) run(legacy, "isMovementBlocked", living::mcc$isMovementBlocked);
    }

    /** {@code getControllingPassenger}, when the mod's class names its steering rider. */
    public static net.minecraft.world.entity.LivingEntity controller(Entity legacy, net.minecraft.world.entity.LivingEntity fallback) {
        if (!declares(legacy, "getControllingPassenger")) return fallback;
        Object rider = run(legacy, "getControllingPassenger", legacy::getControllingPassenger);
        return rider instanceof Entity r && r.mcc$entity instanceof net.minecraft.world.entity.LivingEntity living ? living : null;
    }
}
