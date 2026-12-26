package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /clear}: run by the modern command of the same name. */
public class CommandClearInventory extends ServerCommandDelegate {
    public CommandClearInventory() {
        super("clear", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }

    protected String[] func_147209_d() {
        return mcc$players();
    }
}
