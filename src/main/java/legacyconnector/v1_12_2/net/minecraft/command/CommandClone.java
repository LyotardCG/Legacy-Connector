package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /clone}: run by the modern command of the same name. */
public class CommandClone extends ServerCommandDelegate {
    public CommandClone() {
        super("clone", 2);
    }
}
