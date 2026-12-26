package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /gamerule}: run by the modern command of the same name. */
public class CommandGameRule extends ServerCommandDelegate {
    public CommandGameRule() {
        super("gamerule", 2);
    }
}
