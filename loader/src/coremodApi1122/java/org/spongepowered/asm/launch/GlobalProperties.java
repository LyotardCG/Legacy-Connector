package org.spongepowered.asm.launch;

import net.minecraft.launchwrapper.Launch;

/**
 * Stand-in for SpongePowered Mixin's class of this name, for the isolated pass that runs legacy coremods when no legacy jar brings a Mixin of its own
 * ({@code LaunchClassLoader.mcc$standIn}). The properties live on LaunchWrapper's blackboard, as Mixin's LaunchWrapper service kept them; Mixin counts as started.
 */
public final class GlobalProperties {
    public static final class Keys {
        public static final Keys INIT = of("mixin.initialised");
        public static final Keys AGENTS = of("mixin.agents");
        public static final Keys CONFIGS = of("mixin.configs");
        public static final Keys PLATFORM_MANAGER = of("mixin.platform");
        public static final Keys FML_LOAD_CORE_MOD = of("mixin.launch.fml.loadcoremodmethod");
        public static final Keys FML_GET_REPARSEABLE_COREMODS = of("mixin.launch.fml.reparseablecoremodsmethod");
        public static final Keys FML_CORE_MOD_MANAGER = of("mixin.launch.fml.coremodmanagerclass");
        public static final Keys FML_GET_IGNORED_MODS = of("mixin.launch.fml.ignoredmodsmethod");

        private final String name;

        private Keys(String name) {
            this.name = name;
        }

        public static Keys of(String name) {
            return new Keys(name);
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private GlobalProperties() {}

    public static <T> T get(Keys key) {
        return get(key.name);
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(String key) {
        Object value = Launch.blackboard.get(key);
        return (T) (value == null && key.equals(Keys.INIT.name) ? "stand-in" : value);
    }

    public static void put(Keys key, Object value) {
        put(key.name, value);
    }

    public static void put(String key, Object value) {
        Launch.blackboard.put(key, value);
    }

    public static <T> T get(Keys key, T defaultValue) {
        T value = get(key);
        return value == null ? defaultValue : value;
    }

    public static String getString(Keys key, String defaultValue) {
        Object value = get(key);
        return value == null ? defaultValue : value.toString();
    }
}
