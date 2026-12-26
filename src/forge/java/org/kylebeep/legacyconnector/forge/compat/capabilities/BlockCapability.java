package org.kylebeep.legacyconnector.forge.compat.capabilities;

import net.minecraftforge.common.capabilities.Capability;

/** NeoForge's block capability token on Forge 1.20.1: the Forge capability it stands for (the context type is always the side). */
public record BlockCapability<T, C>(Capability<T> forge) {}
