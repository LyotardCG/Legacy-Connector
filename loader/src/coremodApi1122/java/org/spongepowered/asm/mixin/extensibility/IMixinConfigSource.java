package org.spongepowered.asm.mixin.extensibility;

/**
 * Stand-in for SpongePowered Mixin's class of this name, for the isolated pass that runs legacy coremods when no legacy jar brings a Mixin of its own
 * ({@code LaunchClassLoader.mcc$standIn}). Only a parameter type here.
 */
public interface IMixinConfigSource {}
