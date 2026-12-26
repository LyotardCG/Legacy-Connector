package org.spongepowered.asm.launch;

import org.spongepowered.asm.launch.platform.MixinPlatformManager;

/**
 * Stand-in for SpongePowered Mixin's class of this name, for the isolated pass that runs legacy coremods when no legacy jar brings a Mixin of its own
 * ({@code LaunchClassLoader.mcc$standIn}). The running game has started Mixin already.
 */
public abstract class MixinBootstrap {
    /** Read at run time by plugins that compare it, so no compile-time constant. */
    public static final String VERSION = String.valueOf("0.8.7");
    private static final MixinPlatformManager PLATFORM = new MixinPlatformManager();

    private MixinBootstrap() {}

    public static void init() {}

    public static MixinPlatformManager getPlatform() {
        return PLATFORM;
    }
}
