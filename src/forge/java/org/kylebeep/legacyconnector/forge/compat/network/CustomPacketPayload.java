package org.kylebeep.legacyconnector.forge.compat.network;

import net.minecraft.resources.ResourceLocation;

/** NeoForge 1.21's payload marker on Forge 1.20.1: payloads travel over {@link Payloads#CHANNEL}. */
public interface CustomPacketPayload {
    record Type<T extends CustomPacketPayload>(ResourceLocation id) {}

    Type<? extends CustomPacketPayload> type();
}
