package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /particle}: run by the modern command of the same name. */
public class CommandParticle extends ServerCommandDelegate {
    public CommandParticle() {
        super("particle", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 10;
    }
}
