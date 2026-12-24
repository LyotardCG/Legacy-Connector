package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;

/**
 * Minecraft fields a 1.18.2 mod's mixin {@code @Shadow}s whose form changed by 1.21.1 ({@code $get$} rows of the stage B table):
 * {@code MinecraftServer.registryHolder}, the server's frozen registries, is {@code registryAccess()} now (BYG appends its global features). Shadows of
 * {@code Random} fields are retyped by the loader ({@code Random1182Pass}).
 */
public final class ShadowFields1182 {
    private ShadowFields1182() {}

    /** 1.18.2 {@code MinecraftServer.registryHolder}. */
    public static RegistryAccess.Frozen registryHolder(MinecraftServer server) {
        org.kylepitcock.legacyconnector.v1_19_2.migrate.RegistryOps1192.noteServer(server);   // its world data's settings are read next (BYG)
        return server.registryAccess();
    }
}
