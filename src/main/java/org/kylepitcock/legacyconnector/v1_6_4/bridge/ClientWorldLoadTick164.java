package org.kylepitcock.legacyconnector.v1_6_4.bridge;

/**
 * FML's ModLoader (1.3 to 1.6.4) ran the in-game tick hooks after a client world loaded ({@code TickType.WORLDLOAD}), before the player's first
 * tick: a mod may set up state there that its first packet needs (Smart Moving 14.6 sets up its integrated-server options). Here: on joining a
 * world and on every new client player (respawn, dimension change), when FML's world load fired too. Client only.
 */
public final class ClientWorldLoadTick164 {
    private ClientWorldLoadTick164() {}

    private static boolean registered;

    public static synchronized void register(Runnable tick) {
        if (registered) return;
        registered = true;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn e) -> tick.run());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.client.event.ClientPlayerNetworkEvent.Clone e) -> tick.run());
    }
}
