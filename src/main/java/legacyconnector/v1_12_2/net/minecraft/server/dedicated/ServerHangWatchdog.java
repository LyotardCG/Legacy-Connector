package legacyconnector.v1_12_2.net.minecraft.server.dedicated;

/**
 * Stops a dedicated server (with a crash report) when one tick takes longer than {@code max-tick-time}. The game starts its own when the server starts; a mod
 * may start another thread with this one. It is the game's watchdog: that one reads the server's tick times and its limit from the running server.
 */
public class ServerHangWatchdog implements Runnable {
    private final DedicatedServer server;
    private final long maxTickTime;

    public ServerHangWatchdog(DedicatedServer server) {
        this.server = server;
        this.maxTickTime = server.getMaxTickTime();
    }

    @Override
    public void run() {
        // a limit of 0 or less means no watchdog: the game does not start one then, and neither do the mods that start their own
        if (maxTickTime <= 0) return;
        // it watches a dedicated server; in a client's own world it ends at once
        if (net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer() instanceof net.minecraft.server.dedicated.DedicatedServer host) {
            new net.minecraft.server.dedicated.ServerWatchdog(host).run();
        }
    }
}
