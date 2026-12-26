package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /seed}: run by the modern command of the same name. */
public class CommandShowSeed extends ServerCommandDelegate {
    public CommandShowSeed() {
        super("seed", 2);
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        var server = legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer.getServer();
        return server != null && server.isSinglePlayer() || super.canCommandSenderUseCommand(sender);
    }
}
