package legacyconnector.v1_7_10.net.minecraft.command;

/** {@code /defaultgamemode}: run by the modern command of the same name. */
public class CommandDefaultGameMode extends CommandGameMode {
    public CommandDefaultGameMode() {
        super("defaultgamemode");
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return false;
    }

    protected void setGameType(legacyconnector.v1_7_10.net.minecraft.world.WorldSettings.GameType type) {
        var server = legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer.getServer();
        if (server != null) server.setGameType(type);
    }
}
