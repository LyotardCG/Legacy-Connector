package org.kylebeep.legacyconnector.compat.backport;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import org.kylebeep.legacyconnector.core.LegacyModRecord;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.slf4j.LoggerFactory;

/**
 * MOD-SPECIFIC (Et Futurum Requiem): the public lists of its API, which other mods and scripts fill. With the mod's copies off nothing of the mod reads them
 * any more, the layer hands them to the game's own blocks and mobs ({@link BackportOres}, {@link BackportLists}, {@link BackportCooking}).
 */
final class BackportHosted {
    static final String MOD = "etfuturum";
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    /** One entry of a list: {@code meta} may be the wildcard 32767. */
    record Mapping(Block block, int meta) {}

    private BackportHosted() {}

    /** A class of the mod ("api.DeepslateOreRegistry"), or null when the mod is not here. */
    static Class<?> type(String name) {
        LegacyModRecord mod = LegacyMods.byLegacyId(MOD);
        if (mod == null || mod.mainClass == null) return null;
        try {
            return Class.forName("ganymedes01.etfuturum." + name, true, mod.mainClass.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            missing(name, e);
            return null;
        }
    }

    /** The static or instance field {@code name} of {@code type}; null when it is not there. */
    static Object field(Class<?> type, Object of, String name) {
        try {
            Field f = type.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(of);
        } catch (ReflectiveOperationException | RuntimeException e) {
            missing(type.getName() + "." + name, e);
            return null;
        }
    }

    static Object call(Class<?> type, Object on, String name, Class<?>[] types, Object... args) {
        try {
            return type.getMethod(name, types).invoke(on, args);
        } catch (ReflectiveOperationException | RuntimeException e) {
            missing(type.getName() + "." + name, e);
            return null;
        }
    }

    static Map<?, ?> map(String type, String getter) {
        Class<?> c = type(type);
        return c != null && call(c, null, getter, new Class<?>[0]) instanceof Map<?, ?> m ? m : Map.of();
    }

    static Collection<?> list(String type, String field) {
        Class<?> c = type(type);
        return c != null && field(c, null, field) instanceof Collection<?> l ? new ArrayList<>(l) : List.of();
    }

    /** One of the mod's {@code RegistryMapping}s; null when it is none of a block. */
    static Mapping mapping(Object o) {
        if (o == null || !(call(o.getClass(), o, "getObject", new Class<?>[0]) instanceof Block block)) return null;
        return call(o.getClass(), o, "getMeta", new Class<?>[0]) instanceof Integer meta ? new Mapping(block, meta) : null;
    }

    private static void missing(String what, Throwable why) {
        if (WARNED.add(what)) LoggerFactory.getLogger("LegacyConnector/Backports").warn("{} of {} could not be read; what other mods put there does not reach the game's own content: {}",
                what, MOD, why.toString());
    }
}
