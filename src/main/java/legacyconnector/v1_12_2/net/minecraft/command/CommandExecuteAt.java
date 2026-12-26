package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /execute}: run by the modern command of the same name. */
public class CommandExecuteAt extends ServerCommandDelegate {
    public CommandExecuteAt() {
        super("execute", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
