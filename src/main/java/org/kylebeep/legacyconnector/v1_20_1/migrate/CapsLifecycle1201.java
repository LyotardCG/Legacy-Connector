package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import org.kylebeep.legacyconnector.core.degraded.Ledgers;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * Forge's {@code BlockEntity.setRemoved()} called {@code invalidateCaps()} (1.13.2 to 1.20.1; since 1.16.5 {@code onChunkUnloaded()} did too, which a
 * chunk's unload follows with {@code setRemoved()} here). Mods override it to invalidate the {@code LazyOptional}s they handed out: a pipe that keeps a
 * neighbour's handler learns from that alone that the neighbour is gone. NeoForge's block entity has no such method, so nothing called the override.
 */
public final class CapsLifecycle1201 {
    private CapsLifecycle1201() {}

    /** Per block entity class: the {@code invalidateCaps()} of a translated mod, or null. */
    private static final ClassValue<MethodHandle> INVALIDATE = new ClassValue<>() {
        @Override
        protected MethodHandle computeValue(Class<?> type) {
            OwnMethods1201.Own own = override(type);
            return own == null || !LegacyCallers.fromTranslatedJar(own.owner()) ? null : own.handle();
        }
    };

    /** The nearest {@code invalidateCaps()} a class below the game's own declares; a call of it is virtual. */
    static OwnMethods1201.Own override(Class<?> type) {
        return OwnMethods1201.nearest(type, OwnMethods1201::belowTheGame, "invalidateCaps", void.class);
    }

    /** The block entity has been marked as removed: the mod's own {@code invalidateCaps()} runs, if it has one. */
    public static void removed(Object blockEntity) {
        MethodHandle invalidate = INVALIDATE.get(blockEntity.getClass());
        if (invalidate != null) run(invalidate, blockEntity);
    }

    /** A failure is written down and goes no further: the block entity is on its way out, and its chunk's other ones still have to go. */
    static void run(MethodHandle invalidate, Object blockEntity) {
        try {
            invalidate.invoke(blockEntity);
        } catch (RuntimeException | LinkageError e) {
            Ledgers.swallowed("invalidateCaps", blockEntity, e);
        } catch (Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}
