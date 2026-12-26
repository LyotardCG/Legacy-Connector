package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /effect}: run by the modern command of the same name. */
public class CommandEffect extends ServerCommandDelegate {
    public CommandEffect() {
        super("effect", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }

    protected String[] getAllUsernames() {
        return mcc$players();
    }
}
