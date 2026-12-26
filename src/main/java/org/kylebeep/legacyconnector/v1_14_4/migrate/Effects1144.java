package org.kylebeep.legacyconnector.v1_14_4.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.v1_20_1.migrate.SuperCalls;
import org.slf4j.LoggerFactory;

/**
 * 1.14's {@code EffectInstance.tick(entity)}. Since 1.15 the entity also hands over what to do when an effect that was hidden by a stronger one comes back
 * (the entity then tells its clients and sets the attributes again): a mod's own {@code tick} is called without it, and its super call passes it on.
 */
public final class Effects1144 {
    private Effects1144() {}

    /** An effect instance of a mod with 1.14's {@code tick}. */
    public interface OldTick {
        boolean tick(LivingEntity entity);
    }

    private static final Runnable NOTHING = () -> {};
    /** What the entity handed to the tick that is running on this thread. */
    private static final ThreadLocal<Runnable> EXPIRED = new ThreadLocal<>();

    /** {@code effect.tick(entity)}, called by a mod. */
    public static boolean tick(MobEffectInstance effect, LivingEntity entity) {
        return effect.tick(entity, NOTHING);
    }

    /** 1.21.1's {@code tick} of a marked instance. */
    public static boolean bridgedTick(Object effect, LivingEntity entity, Runnable expired) {
        Runnable outer = EXPIRED.get();
        EXPIRED.set(expired);
        try {
            return ((OldTick) effect).tick(entity);
        } finally {
            if (outer == null) EXPIRED.remove();
            else EXPIRED.set(outer);
        }
    }

    /** {@code super.tick(entity)}. */
    public static boolean superTick(Object effect, LivingEntity entity) {
        Class<?> caller = effect.getClass();
        while (caller.getSuperclass() != null && !caller.getSuperclass().getName().startsWith("net.minecraft.")) caller = caller.getSuperclass();
        Runnable expired = EXPIRED.get();
        try {
            MethodHandle h = SuperCalls.superMethod(effect, caller.getName().replace('.', '/'), "tick",
                    MethodType.methodType(boolean.class, LivingEntity.class, Runnable.class));
            if (h != null) return (Boolean) h.invokeWithArguments(entity, expired == null ? NOTHING : expired);
        } catch (Throwable t) {
            LoggerFactory.getLogger("LegacyConnector/1.14.4").error("1.14.4 effect {}: super.tick failed, the effect ends", caller.getName(), t);
        }
        return false;
    }
}
