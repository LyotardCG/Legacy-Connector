package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /enchant}: run by the modern command of the same name. */
public class CommandEnchant extends ServerCommandDelegate {
    public CommandEnchant() {
        super("enchant", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }

    protected String[] getListOfPlayers() {
        return mcc$players();
    }
}
