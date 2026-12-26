package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import legacyconnector.v1_20_1.Caps1201;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * Forge's end of a capability (1.13.2 to 1.20.1): {@code BlockEntity.setRemoved()} and {@code Entity.remove()} called {@code invalidateCaps()}, which mods
 * override to invalidate the {@code LazyOptional}s they handed out, so that a neighbour that keeps one learns that the machine is gone, or to tell another
 * mod (Create takes its ComputerCraft peripheral down there). It also ran the listeners a mod gave to {@code AttachCapabilitiesEvent.addListener}. NeoForge
 * has no such method, so nothing called either.
 *
 * <p>Players are left out by the caller: 1.16's Forge kept a dead player's capabilities until the clone event had copied them, 1.17 and later mods revive
 * them first; the layer keeps them readable for both.</p>
 */
public final class CapsInvalidation1201 {
    private CapsInvalidation1201() {}

    /** Per class: the {@code invalidateCaps()} of a translated mod's class, or one a mod's mixin added to a game class; else null. */
    private static final ClassValue<MethodHandle> OVERRIDE = new ClassValue<>() {
        @Override
        protected MethodHandle computeValue(Class<?> type) {
            return find(type, c -> c.getName().startsWith("net.minecraft.") || LegacyCallers.fromTranslatedJar(c));
        }
    };

    static MethodHandle find(Class<?> type, java.util.function.Predicate<Class<?>> forge) {
        OwnMethods1201.Own own = OwnMethods1201.nearest(type, c -> true, "invalidateCaps", void.class);
        return own == null || !forge.test(own.owner()) ? null : own.handle();
    }

    private static final MethodHandle LISTENERS;

    static {
        try {
            LISTENERS = MethodHandles.lookup().findStatic(Caps1201.class, "invalidate", java.lang.invoke.MethodType.methodType(void.class, Object.class));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * The object left the world: the mod's {@code invalidateCaps()} runs, whose {@code super} call tells the listeners ({@link ApiCompat}, once as in Forge);
     * without one they are told here.
     */
    public static void removed(Object object) {
        MethodHandle override = OVERRIDE.get(object.getClass());
        run(override != null ? override : LISTENERS, object);
    }

    /** A mod's failure is written down and does not stop the removal ({@link CapsLifecycle1201#run}). */
    static void run(MethodHandle override, Object object) {
        if (override != null) CapsLifecycle1201.run(override, object);
    }
}
