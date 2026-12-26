package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /title}: run by the modern command of the same name. */
public class CommandTitle extends ServerCommandDelegate {
    public CommandTitle() {
        super("title", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
