package org.spongepowered.asm.mixin;

import java.util.Collections;
import java.util.Set;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigSource;

/**
 * Stand-in for SpongePowered Mixin's class of this name, for the isolated pass that runs legacy coremods when no legacy jar brings a Mixin of its own
 * ({@code LaunchClassLoader.mcc$standIn}). A config named here is untranslated; the loader registers the translated ones, and the plugin runs once more in the game.
 */
public final class Mixins {
    private Mixins() {}

    public static void addConfiguration(String config) {}

    public static void addConfiguration(String config, IMixinConfigSource source) {}

    public static void addConfigurations(String... configs) {}

    public static void addConfigurations(String[] configs, IMixinConfigSource source) {}

    public static void registerErrorHandlerClass(String handler) {}

    public static int getUnvisitedCount() {
        return 0;
    }

    public static Set<?> getConfigs() {
        return Collections.emptySet();
    }
}
