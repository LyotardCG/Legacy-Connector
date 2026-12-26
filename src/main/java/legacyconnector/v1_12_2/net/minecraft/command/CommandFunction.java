package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /function}: run by the modern command of the same name. */
public class CommandFunction extends ServerCommandDelegate {
    public CommandFunction() {
        super("function", 2);
    }
}
