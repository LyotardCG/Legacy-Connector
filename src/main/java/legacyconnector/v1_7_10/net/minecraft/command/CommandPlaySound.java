package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /playsound}: run by the modern command of the same name. */
public class CommandPlaySound extends ServerCommandDelegate {
    public CommandPlaySound() {
        super("playsound", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 1;
    }
}
