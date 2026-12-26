package org.spongepowered.asm.launch.platform;

/**
 * Stand-in for SpongePowered Mixin's class of this name, for the isolated pass that runs legacy coremods when no legacy jar brings a Mixin of its own
 * ({@code LaunchClassLoader.mcc$standIn}). The loader registers the translated configs of a jar's manifest itself.
 */
public class MixinPlatformManager {
    public void init() {}

    public void inject() {}
}
