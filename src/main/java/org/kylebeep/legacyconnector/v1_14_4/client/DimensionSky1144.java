package org.kylebeep.legacyconnector.v1_14_4.client;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.multiplayer.ClientLevel;
import org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyDimension1152;
import org.slf4j.LoggerFactory;

/**
 * Forge 28's four sky methods of a mod's {@code Dimension} ({@code getSunBrightness}, {@code getSkyColor}, {@code getCloudColor},
 * {@code getStarBrightness}): its client level asked the dimension, whose own answer was the game's value. The 1.21.1 client level asks here
 * ({@code ClientLevelDimensionSky1144Mixin}); a dimension that overrides none of them costs one lookup.
 */
public final class DimensionSky1144 {
    private static final ThreadLocal<Boolean> OWN = ThreadLocal.withInitial(() -> false);
    private static final Map<Class<?>, Set<String>> OVERRIDDEN = new ConcurrentHashMap<>();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
    private static final Set<String> NAMES = Set.of("getSunBrightness", "getSkyColor", "getCloudColor", "getStarBrightness");

    private DimensionSky1144() {}

    /** The game's own value, without the dimension: Forge's {@code ...Body} methods. */
    public static <T> T own(Supplier<T> read) {
        boolean before = OWN.get();
        OWN.set(true);
        try {
            return read.get();
        } finally {
            OWN.set(before);
        }
    }

    /** {@code current}, or what the level's 1.14.4 dimension makes of it when it overrides {@code method}. */
    public static <T> T ask(ClientLevel level, String method, T current, Function<LegacyDimension1152, T> call) {
        if (OWN.get()) return current;
        LegacyDimension1152 dimension = LegacyDimension1152.ofMod(level);
        if (dimension == null || !overridden(dimension.getClass()).contains(method)) return current;
        String key = dimension.getClass().getName() + "." + method;
        if (FAILED.contains(key)) return current;
        try {
            T answer = own(() -> call.apply(dimension));
            return answer == null ? current : answer;
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(key)) LoggerFactory.getLogger("LegacyConnector/1.14.4").error("{} failed; the game's own value is used from now on", key, e);
            return current;
        }
    }

    /** Which of the four a dimension class declares itself (or a class between it and the layer's). */
    public static Set<String> overridden(Class<?> type) {
        return OVERRIDDEN.computeIfAbsent(type, t -> {
            Set<String> out = new java.util.HashSet<>();
            for (Class<?> c = t; c != null && c != LegacyDimension1152.class; c = c.getSuperclass()) {
                for (java.lang.reflect.Method m : c.getDeclaredMethods()) if (NAMES.contains(m.getName()) && !m.isSynthetic()) out.add(m.getName());
            }
            return Set.copyOf(out);
        });
    }
}
