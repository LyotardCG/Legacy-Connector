package legacyconnector.v1_12_2.net.minecraft.command;

/** {@code /defaultgamemode}: run by the modern command of the same name. */
public class CommandDefaultGameMode extends CommandGameMode {
    public CommandDefaultGameMode() {
        super("defaultgamemode");
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return false;
    }

    protected void setDefaultGameType(legacyconnector.v1_12_2.net.minecraft.world.GameType type, legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server) {
        var m = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (m != null) m.setDefaultGameType(type.mcc$modern());
    }
}
