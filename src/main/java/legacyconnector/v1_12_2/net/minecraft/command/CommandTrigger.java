package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /trigger}: run by the modern command of the same name. */
public class CommandTrigger extends ServerCommandDelegate {
    public CommandTrigger() {
        super("trigger", 0);
    }
}
