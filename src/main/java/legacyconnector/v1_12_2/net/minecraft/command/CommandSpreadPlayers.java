package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /spreadplayers}: run by the modern command of the same name. */
public class CommandSpreadPlayers extends ServerCommandDelegate {
    public CommandSpreadPlayers() {
        super("spreadplayers", 2);
    }
}
