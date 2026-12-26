package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /kill}: run by the modern command of the same name. */
public class CommandKill extends ServerCommandDelegate {
    public CommandKill() {
        super("kill", 0);
    }

    /** 1.7.10 knew only the sender. */
    @Override
    protected String[] mcc$translateArguments(String[] args) {
        return new String[0];
    }
}
