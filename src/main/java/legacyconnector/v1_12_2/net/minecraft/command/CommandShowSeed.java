package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /seed}: run by the modern command of the same name. */
public class CommandShowSeed extends ServerCommandDelegate {
    public CommandShowSeed() {
        super("seed", 2);
    }

    @Override
    public boolean checkPermission(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender) {
        return server.isSinglePlayer() || super.checkPermission(server, sender);
    }
}
