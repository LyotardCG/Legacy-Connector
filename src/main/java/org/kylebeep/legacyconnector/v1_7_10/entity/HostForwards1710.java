package org.kylebeep.legacyconnector.v1_7_10.entity;

import java.util.ArrayList;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.SoundBridge;

/**
 * Methods of a 1.7.10 entity that the game asked it and that the hosts forward when the mod's class declares them (the 1.12.2 twin is
 * {@code HostForwards1122}). A null (or false) answer means "not overridden": the host keeps the modern behaviour. Some legacy defaults
 * answer through the modern method; a mod's override that calls {@code super} then comes back here and is sent on to the modern method.
 */
public final class HostForwards1710 {
    private static final Class<?>[] LIVING = {EntityLivingBase.class};
    private static final ThreadLocal<ArrayList<Object>> ACTIVE = ThreadLocal.withInitial(ArrayList::new);

    private HostForwards1710() {}

    private static boolean declares(Entity legacy, String name, Class<?>... params) {
        return legacy != null && LegacyHosts.overrides(legacy.getClass(), name, params);
    }

    private static <T> T guarded(Entity legacy, String what, Supplier<T> call) {
        var active = ACTIVE.get();
        for (int i = 0; i < active.size(); i += 2) if (active.get(i) == legacy && active.get(i + 1) == what) return null;
        active.add(legacy);
        active.add(what);
        try {
            return call.get();
        } catch (RuntimeException | LinkageError e) {
            LegacyHosts.failed(legacy.getClass(), what, e);
            return null;
        } finally {
            active.remove(active.size() - 1);
            active.remove(active.size() - 1);
        }
    }

    /** {@code doBlockCollisions}: true when the mod's method ran in place of the modern one. */
    public static boolean blockCollisions(Entity legacy) {
        return declares(legacy, "doBlockCollisions") && guarded(legacy, "doBlockCollisions", () -> {
            legacy.doBlockCollisions();
            return Boolean.TRUE;
        }) != null;
    }

    /** {@code canRenderOnFire}: whether flames are drawn on the entity. */
    public static Boolean rendersOnFire(Entity legacy) {
        if (declares(legacy, "canRenderOnFire")) return guarded(legacy, "canRenderOnFire", legacy::canRenderOnFire);
        // 1.7.10 drew the flames by isBurning(), which a blaze answers by its attack and not by a fire it cannot catch
        return legacy != null && legacy.mcc$answers("isBurning") ? guarded(legacy, "isBurning", legacy::isBurning) : null;
    }

    /** {@code shouldSetPosAfterLoading}: true but for the hanging entities, which place themselves while they read their data; null leaves it to the game. */
    public static Boolean setsPosAfterLoading(Entity legacy) {
        return legacy == null ? null : guarded(legacy, "shouldSetPosAfterLoading", legacy::mcc$setsPosAfterLoading);
    }

    /** Forge's {@code canRiderInteract}: a rider may hit and use things around it. */
    public static Boolean riderInteract(Entity legacy) {
        return declares(legacy, "canRiderInteract") ? guarded(legacy, "canRiderInteract", legacy::canRiderInteract) : null;
    }

    /** {@code getSplashSound}: the sound of falling into water. */
    public static net.minecraft.sounds.SoundEvent splashSound(Entity legacy) {
        if (!declares(legacy, "getSplashSound")) return null;
        String name = guarded(legacy, "getSplashSound", legacy::mcc$splashSound);
        return name == null ? null : SoundBridge.sound(name);
    }

    /** {@code handleWaterMovement}: whether the entity is in water after it; the splash runs when the game's own method finds the entity falling in. */
    public static Boolean inWater(Entity legacy, Runnable splash) {
        return declares(legacy, "handleWaterMovement") ? guarded(legacy, "handleWaterMovement", () -> legacy.mcc$handleWater(splash)) : null;
    }

    /** {@code handleLavaMovement}: whether the entity is in lava. */
    public static Boolean inLava(Entity legacy) {
        return declares(legacy, "handleLavaMovement") || legacy != null && legacy.mcc$answers("handleLavaMovement")
                ? guarded(legacy, "handleLavaMovement", legacy::handleLavaMovement) : null;
    }

    /** The shim's classes that light themselves (magma cube, blaze, wither, fireball, orb...): what a mod's subclass inherits. */
    private static final ClassValue<Boolean> LIT = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            Class<?> c = type;
            while (c != null && !c.getName().startsWith("legacyconnector.")) c = c.getSuperclass();
            try {
                return c != null && c.getMethod("getBrightnessForRender", float.class).getDeclaringClass() != Entity.class;
            } catch (NoSuchMethodException | LinkageError e) {
                return false;
            }
        }
    };

    /**
     * {@code getBrightnessForRender} of an entity whose class (the mod's, or the old game's below it) lights itself: the light the old render manager drew it
     * with, full when it burns. The packing (sky &lt;&lt; 20 | block &lt;&lt; 4) is the modern one. Null: the light where it stands.
     */
    public static Integer brightness(Entity legacy, float partial) {
        if (legacy == null || !declares(legacy, "getBrightnessForRender", float.class) && !LIT.get(legacy.getClass())) return null;
        return guarded(legacy, "getBrightnessForRender", () -> legacy.isBurning() ? 15728880 : legacy.getBrightnessForRender(partial));
    }

    /** {@code getMaxSafePointTries}: how deep a drop the mob's paths take. */
    public static Integer maxFall(Entity legacy) {
        return declares(legacy, "getMaxSafePointTries") || legacy != null && legacy.mcc$answers("getMaxSafePointTries") ? guarded(legacy, "getMaxSafePointTries", legacy::getMaxSafePointTries) : null;
    }

    /** {@code allowLeashing}: whether a lead can be put on the mob. */
    public static Boolean leashable(Entity legacy) {
        return legacy instanceof EntityLiving living ? guarded(legacy, "allowLeashing", living::allowLeashing) : null;
    }

    /** Whether the mod's class has a {@code collideWithNearbyEntities} of its own. */
    public static boolean pushesItself(Entity legacy) {
        return legacy instanceof EntityLivingBase && declares(legacy, "collideWithNearbyEntities");
    }

    /** {@code collideWithNearbyEntities}: true when the mod's method ran in place of the modern pushing. */
    public static boolean pushesEntities(Entity legacy) {
        if (!(legacy instanceof EntityLivingBase living) || !pushesItself(legacy)) return false;
        return guarded(legacy, "collideWithNearbyEntities", () -> {
            living.mcc$collideWithNearbyEntities();
            return Boolean.TRUE;
        }) != null;
    }

    /** {@code setRevengeTarget}: true when the mod's method took the attacker (null: forgotten). */
    public static boolean revenge(Entity legacy, net.minecraft.world.entity.LivingEntity attacker) {
        if (!(legacy instanceof EntityLivingBase living) || !declares(legacy, "setRevengeTarget", LIVING) && !legacy.mcc$answers("setRevengeTarget")) return false;
        var view = attacker == null ? null : EntityBridge.wrap(attacker) instanceof EntityLivingBase l ? l : null;
        if (attacker != null && view == null) return false;
        return guarded(legacy, "setRevengeTarget", () -> {
            living.setRevengeTarget(view);
            return Boolean.TRUE;
        }) != null;
    }
}
