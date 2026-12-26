package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /debug}: run by the modern command of the same name. */
public class CommandDebug extends ServerCommandDelegate {
    public CommandDebug() {
        super("debug", 3);
    }
}
