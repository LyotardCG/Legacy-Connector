package org.kylebeep.legacyconnector.compat.kotlin;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.slf4j.LoggerFactory;
import sun.misc.Unsafe;

/**
 * LIBRARY COMPAT (Kotlin): every package of Kotlin's own libraries is visible to every mod, as on Forge 1.20.1 and before. There Kotlin for Forge held the
 * libraries in one jar with an {@code Automatic-Module-Name}, and an automatic module exports all it has. Its builds for 1.21.1 carry them as nested jars of
 * their own, and {@code kotlin-reflect} describes a module that exports {@code kotlin.reflect.full} and {@code kotlin.reflect.jvm} only: a mod whose Jackson
 * catches {@code kotlin.reflect.jvm.internal.KotlinReflectionInternalError} (jackson-module-kotlin 2.14) no longer links.
 *
 * <p>Two things hold a package back and both are lifted: the module system (exported to all here, not opened), and the game's class loader, whose table of
 * the packages in the layers above it is filled from the module descriptions. A package that some module already offers there keeps its owner. Runs once,
 * before any mod class loads, and only with translated Forge 1.13.2-1.20.1 mods. Read in Kotlin for Forge 4.11.0, 5.12.0 and 5.13.0, SecureJarHandler 3.0.8.
 */
@SuppressWarnings({"deprecation", "removal"})
public final class KotlinPackages {
    private KotlinPackages() {}

    private static boolean done;

    /** @param inside a class of the game layer */
    public static synchronized void show(Class<?> inside) {
        if (done) return;
        done = true;
        ModuleLayer layer = inside.getModule().getLayer();
        if (layer == null) return;
        try {
            int shown = show(layer, inside.getClassLoader());
            if (shown > 0) LoggerFactory.getLogger("LegacyConnector/Kotlin").info("{} internal package(s) of Kotlin's libraries are visible to mods, as on 1.20.1", shown);
        } catch (Throwable t) {
            LoggerFactory.getLogger("LegacyConnector/Kotlin").warn("Kotlin's internal packages stay hidden; translated mods that use them do not load", t);
        }
    }

    /** Shows the packages of Kotlin's modules in {@code layer} and the layers above it to all modules and to {@code loader}; returns how many were hidden. */
    static int show(ModuleLayer layer, ClassLoader loader) throws Throwable {
        MethodHandles.Lookup trusted = trusted();
        MethodHandle export = trusted.findVirtual(Module.class, "implAddExports", MethodType.methodType(void.class, String.class));
        Map<String, ClassLoader> above = packagesAbove(trusted, loader);
        int shown = 0;
        Set<ModuleLayer> layers = new LinkedHashSet<>();
        collect(layer, layers);
        for (ModuleLayer l : layers) {
            for (Module module : l.modules()) {
                if (!kotlin(module.getName())) continue;
                for (String name : module.getPackages()) {
                    // SecureJarHandler makes every described module an open one: it says each package is exported, the loader's table has the declared ones only
                    boolean hidden = !module.isExported(name);
                    if (hidden) export.invoke(module, name);
                    if (above != null && module.getClassLoader() != loader && above.putIfAbsent(name, module.getClassLoader()) == null) hidden = true;
                    if (hidden) shown++;
                }
            }
        }
        return shown;
    }

    /** Kotlin's own modules (kotlin.stdlib, kotlin.reflect, kotlinx.coroutines.core, ...), not a mod whose id starts with the word. */
    static boolean kotlin(String module) {
        return module.equals("kotlin") || module.startsWith("kotlin.") || module.startsWith("kotlinx.");
    }

    private static void collect(ModuleLayer layer, Set<ModuleLayer> into) {
        if (layer == ModuleLayer.boot() || !into.add(layer)) return;
        for (ModuleLayer parent : layer.parents()) collect(parent, into);
    }

    /** The table by which SecureJarHandler's loader finds a package of a layer above its own; null for another kind of loader. */
    @SuppressWarnings("unchecked")
    private static Map<String, ClassLoader> packagesAbove(MethodHandles.Lookup trusted, ClassLoader loader) throws Throwable {
        for (Class<?> c = loader == null ? null : loader.getClass(); c != null; c = c.getSuperclass()) {
            if (c.getName().equals("cpw.mods.cl.ModuleClassLoader")) {
                return (Map<String, ClassLoader>) trusted.findGetter(c, "parentLoaders", Map.class).invoke(loader);
            }
        }
        return null;
    }

    private static MethodHandles.Lookup trusted() throws ReflectiveOperationException {
        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        Field lookup = MethodHandles.Lookup.class.getDeclaredField("IMPL_LOOKUP");
        return (MethodHandles.Lookup) unsafe.getObject(unsafe.staticFieldBase(lookup), unsafe.staticFieldOffset(lookup));
    }
}
