package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /fill}: run by the modern command of the same name. */
public class CommandFill extends ServerCommandDelegate {
    public CommandFill() {
        super("fill", 2);
    }
}
