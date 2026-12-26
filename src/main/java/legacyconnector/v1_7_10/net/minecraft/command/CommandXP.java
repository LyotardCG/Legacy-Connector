package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /xp <amount>[L] [player]}: run by the modern {@code /experience}. */
public class CommandXP extends ServerCommandDelegate {
    public CommandXP() {
        super("xp", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 1;
    }

    protected String[] getAllUsernames() {
        return mcc$players();
    }
}
