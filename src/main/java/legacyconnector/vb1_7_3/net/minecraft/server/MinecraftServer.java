package legacyconnector.vb1_7_3.net.minecraft.server;

import legacyconnector.vb1_7_3.net.minecraft.server.command.CommandOutput;
import legacyconnector.vb1_7_3.net.minecraft.world.ServerWorld;
import legacyconnector.vb1_7_3.net.minecraft.world.World;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.vb1_7_3.DimensionsB173;

/**
 * Beta 1.7.3 {@code MinecraftServer} as ModLoader(MP) mods reach it ({@code ModLoader.getMinecraftServerInstance()}). Mods call it from their
 * static initialisers and constructors, long before the modern server exists, so the one instance is always available: {@link #sendMessage}
 * goes to the server console and, when the modern server is running, to its players. Worlds and players are those of the server running now.
 */
public class MinecraftServer implements CommandOutput {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/b1.7.3");
    private static final MinecraftServer INSTANCE = new MinecraftServer();

    /** Beta's {@code configManager}. */
    public PlayerManager playerManager = new PlayerManager(this);

    public static MinecraftServer mcc$instance() {
        return INSTANCE;
    }

    private static net.minecraft.server.MinecraftServer live() {
        return net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
    }

    /** The original logged the message to the console; ModLoaderMP mods use it for their start-up notes. */
    @Override public void sendMessage(String message) {
        if (message == null) return;
        LOG.info("[Server] {}", message);
        var server = live();
        if (server != null) server.getPlayerList().broadcastSystemMessage(net.minecraft.network.chat.Component.literal(message), false);
    }

    /** Beta's {@code logWarning}. */
    public void warn(String message) { LOG.warn("[Server] {}", message); }

    /** Beta's {@code getUsername} of the console. */
    @Override public String getName() { return "CONSOLE"; }

    /** Beta's {@code getFile}: a file in the server's folder. */
    public java.io.File getFile(String name) { return new java.io.File(name); }

    /** Beta's {@code getWorldManager}: the world of a dimension, the overworld for an id no dimension has. */
    public ServerWorld getWorld(int dimension) {
        var server = live();
        if (server == null) return null;
        var level = level(server, dimension);
        return (ServerWorld) World.mcc$wrap(level == null ? server.overworld() : level);
    }

    private static net.minecraft.server.level.ServerLevel level(net.minecraft.server.MinecraftServer server, int dimension) {
        if (dimension == 0) return server.overworld();
        if (dimension == -1) return server.getLevel(Level.NETHER);
        var key = DimensionsB173.levelKey(dimension);
        return key == null ? null : server.getLevel(key);
    }

    /**
     * Beta's {@code worldMngr}: the overworld, the nether, then the dimensions Beta mods registered. Levels of the game's later versions and
     * of modern mods are left out: a mod counts on the place in the array being Beta's. Empty while no server runs (Beta's was null then).
     */
    public static ServerWorld[] mcc$get$worlds(MinecraftServer original) {
        var server = live();
        if (server == null) return new ServerWorld[0];
        var worlds = new java.util.ArrayList<ServerWorld>();
        for (var key : java.util.List.of(Level.OVERWORLD, Level.NETHER)) {
            var level = server.getLevel(key);
            if (level != null) worlds.add((ServerWorld) World.mcc$wrap(level));
        }
        for (var level : server.getAllLevels()) {
            Integer id = DimensionsB173.registeredId(level);
            if (id != null && level.dimension() != Level.OVERWORLD && level.dimension() != Level.NETHER) worlds.add((ServerWorld) World.mcc$wrap(level));
        }
        return worlds.toArray(new ServerWorld[0]);
    }

    /** Beta's {@code isServerRunning(server)}: from its start until it stops. */
    public static boolean method_2163(MinecraftServer original) {
        var server = live();
        return server != null && server.isRunning();
    }

    public static boolean mcc$get$running(MinecraftServer original) { return method_2163(original); }

    /** Beta's {@code allowFlight}, the server's own setting. */
    public static boolean mcc$get$flightEnabled(MinecraftServer original) {
        var server = live();
        return server != null && server.isFlightAllowed();
    }

    public static void mcc$set$flightEnabled(MinecraftServer original, boolean allowed) {
        var server = live();
        if (server != null) server.setFlightAllowed(allowed);
    }
}
