package legacyconnector.vb1_7_3.net.minecraft.server.command;

/** Beta's {@code ConsoleCommandHandler}, which a mod's command hook is handed; the game's own commands are the native server's. */
public class ServerCommandHandler {
    private static final ServerCommandHandler INSTANCE = new ServerCommandHandler(legacyconnector.vb1_7_3.net.minecraft.server.MinecraftServer.mcc$instance());
    private final legacyconnector.vb1_7_3.net.minecraft.server.MinecraftServer server;

    public ServerCommandHandler(legacyconnector.vb1_7_3.net.minecraft.server.MinecraftServer server) { this.server = server; }

    public static ServerCommandHandler mcc$instance() { return INSTANCE; }
}
