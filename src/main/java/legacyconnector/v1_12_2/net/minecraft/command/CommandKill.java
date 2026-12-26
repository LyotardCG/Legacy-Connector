package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /kill}: run by the modern command of the same name. */
public class CommandKill extends ServerCommandDelegate {
    public CommandKill() {
        super("kill", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
