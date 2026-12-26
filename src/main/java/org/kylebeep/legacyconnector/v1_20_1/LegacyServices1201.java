package org.kylebeep.legacyconnector.v1_20_1;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kylebeep.legacyconnector.core.flags.Flags;
import org.kylebeep.legacyconnector.util.Declared;

/**
 * The ModLauncher transformation services of hosted 1.20.1 service jars (loader {@code transform.LegacyServices1201}). Forge ran them from mods/ before
 * the game started; a settings mod's companion restores a pack's default options there on the first start, so the services run before Minecraft reads
 * {@code options.txt} (client: {@code ClientLegacyServicesMixin}, before {@code new Options}; server: when the runtime starts). Each service is built
 * from the game layer, the class the mods that use it see, and gets {@code onLoad} and {@code initialize} with ModLauncher's environment. Transformers
 * it returns are not applied (logged). Once per launch; a failing service is logged and the others run.
 */
public final class LegacyServices1201 {
    private LegacyServices1201() {}

    private static final Logger LOG = LogManager.getLogger("LegacyConnector/Services1201");
    private static boolean ran;

    /** The service class names the loader listed. */
    static List<String> listed() {
        List<String> out = new ArrayList<>();
        for (String s : Flags.FORGE1201_SERVICES.get("").split(",")) if (!s.isBlank()) out.add(s.strip());
        return out;
    }

    /** Runs every listed service once (the first call wins). */
    public static synchronized void runEarly() {
        if (ran) return;
        ran = true;
        List<String> services = listed();
        if (services.isEmpty()) return;
        Object env = environment();
        for (String name : services) run(name, env, LegacyServices1201.class.getClassLoader());
    }

    /** ModLauncher's environment, or null outside a ModLauncher launch (unit tests). */
    static Object environment() {
        try {
            Class<?> launcher = Class.forName("cpw.mods.modlauncher.Launcher");
            Object instance = launcher.getField("INSTANCE").get(null);
            return instance == null ? null : Declared.publicMethod(launcher, "environment").invoke(instance);
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    /** Builds one service and runs its {@code onLoad} and {@code initialize}; true when both ran. */
    static boolean run(String name, Object env, ClassLoader loader) {
        try {
            Class<?> type = Class.forName(name, true, loader);
            Object service = Declared.constructor(type).newInstance();
            for (Method m : Declared.publicMethods(type)) {
                if (m.getName().equals("onLoad") && m.getParameterCount() == 2) m.invoke(service, env, Set.of());
            }
            for (Method m : Declared.publicMethods(type)) {
                if (m.getName().equals("initialize") && m.getParameterCount() == 1) m.invoke(service, env);
            }
            try {
                Object transformers = Declared.publicMethod(type, "transformers").invoke(service);
                if (transformers instanceof java.util.Collection<?> c && !c.isEmpty()) {
                    LOG.warn("Legacy Connector: legacy ModLauncher service {} returns {} class transformer(s); they are not applied on NeoForge 1.21.1", name, c.size());
                }
            } catch (NoSuchMethodException ignored) {
                // a service without the method
            }
            LOG.info("Legacy Connector: ran legacy ModLauncher service {} before the game started", name);
            return true;
        } catch (InvocationTargetException e) {
            LOG.error("Legacy Connector: legacy ModLauncher service {} failed", name, e.getCause());
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOG.error("Legacy Connector: could not run legacy ModLauncher service {}", name, e);
        }
        return false;
    }
}
