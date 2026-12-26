package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /xp <amount>[L] [player]}: run by the modern {@code /experience}. */
public class CommandXP extends ServerCommandDelegate {
    public CommandXP() {
        super("xp", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 1;
    }
}
