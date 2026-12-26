package org.kylebeep.legacyconnector.forge.compat.capabilities;

import net.minecraftforge.common.capabilities.Capability;

/** NeoForge's item capability token on Forge 1.20.1: the Forge capability it stands for. */
public record ItemCapability<T, C>(Capability<T> forge) {}
