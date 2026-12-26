package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.nio.file.Path;
import java.util.function.Supplier;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.neoforged.fml.event.lifecycle.FMLDedicatedServerSetupEvent;

/**
 * Forge 28's to 36's {@code FMLDedicatedServerSetupEvent.getServerSupplier()}. Mods are now loaded before the server object is made, so the supplier has
 * none to give during the event; what mods ask it for, the server's properties, is in the file by then.
 */
public final class DedicatedSetup1165 {
    private static DedicatedServerProperties early;

    private DedicatedSetup1165() {}

    /** The running dedicated server, null while mods are set up. */
    public static Supplier<DedicatedServer> serverSupplier(FMLDedicatedServerSetupEvent event) {
        return () -> net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer() instanceof DedicatedServer server ? server : null;
    }

    /** {@code server.getProperties()}; without a server yet, the properties as server.properties has them. */
    public static synchronized DedicatedServerProperties properties(DedicatedServer server) {
        if (server != null) return server.getProperties();
        if (early == null) early = DedicatedServerProperties.fromFile(Path.of("server.properties"));
        return early;
    }
}
