package org.kylebeep.legacyconnector.core;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import org.kylebeep.legacyconnector.core.degraded.Ledgers;
import org.kylebeep.legacyconnector.util.LegacyCallers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A block entity of a translated mod whose update tag fails while its chunk is sent is sent without data, instead of ending the game: the packet is
 * built in the server's tick, so one block (a machine placed by the debug world or a command, never set up by its item) took the whole server down.
 *
 * <p>A deliberate difference: on the mod's own version the same failure was the same crash. The client gets the block entity as a new one, the mod is
 * named once per class, and block entities of the game and of modern mods fail as before.
 */
public final class ChunkTagGuard {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ChunkTags");
    private static final Set<Class<?>> FAILED = ConcurrentHashMap.newKeySet();

    private ChunkTagGuard() {}

    /** The tag, or an empty one when a translated block entity fails to write it. */
    public static CompoundTag tag(Object blockEntity, Supplier<CompoundTag> original) {
        return orElse(blockEntity, original, new CompoundTag());
    }

    /** What the block entity gives, or {@code none} when a translated one fails. */
    public static <T> T orElse(Object blockEntity, Supplier<T> original, T none) {
        return orElse(blockEntity, original, none, LegacyCallers::fromTranslatedJar);
    }

    static <T> T orElse(Object blockEntity, Supplier<T> original, T none, Predicate<Class<?>> translated) {
        try {
            return original.get();
        } catch (RuntimeException | LinkageError e) {
            Class<?> type = blockEntity.getClass();
            if (!translated.test(type)) throw e;
            if (FAILED.add(type)) {
                LOG.error("Legacy Connector: {} failed to write what is sent to players about it; sent without that (logged once)", type.getName(), e);
                Ledgers.swallowed("update tag of a block entity", blockEntity, e);
            }
            return none;
        }
    }
}
