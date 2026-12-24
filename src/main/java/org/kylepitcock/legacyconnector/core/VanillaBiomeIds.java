package org.kylepitcock.legacyconnector.core;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * The runtime's view of the loader's table of vanilla biome ids 1.18 renamed or removed ({@code loader.resource.VanillaBiomes}): one table for the
 * data converters and every runtime layer that meets an old biome id by name (biome modifiers, lookups by name of 1.16 and later mods).
 */
public final class VanillaBiomeIds {
    private static volatile boolean looked;
    private static MethodHandle current;

    private VanillaBiomeIds() {
    }

    /**
     * The 1.21.1 id of a vanilla biome id ({@code "minecraft:mountains"} is {@code "minecraft:windswept_hills"}), null for one 1.21.1 removed without a
     * successor, and the id itself for any other id (a current vanilla biome or a mod's), also when the loader's table cannot be reached.
     */
    public static String current(String id) {
        MethodHandle h = handle();
        if (h == null || id == null) return id;
        try {
            return (String) h.invokeExact(id);
        } catch (Throwable t) {
            return id;
        }
    }

    /** Whether 1.21.1 has no biome for this vanilla id (one 1.18 removed without a successor). */
    public static boolean removed(String id) {
        return id != null && handle() != null && current(id) == null;
    }

    private static MethodHandle handle() {
        if (looked) return current;
        synchronized (VanillaBiomeIds.class) {
            if (!looked) {
                try {
                    Class<?> c = Class.forName("org.kylepitcock.legacyconnector.loader.resource.VanillaBiomes", true, VanillaBiomeIds.class.getClassLoader());
                    current = MethodHandles.publicLookup().findStatic(c, "current", MethodType.methodType(String.class, String.class));
                } catch (ReflectiveOperationException | LinkageError e) {
                    current = null; // no loader table: ids are kept as they are
                }
                looked = true;
            }
        }
        return current;
    }
}
