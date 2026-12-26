package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /setidletimeout}: run by the modern command of the same name. */
public class CommandSetPlayerTimeout extends ServerCommandDelegate {
    public CommandSetPlayerTimeout() {
        super("setidletimeout", 3);
    }
}
