package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /spawnpoint}: run by the modern command of the same name. */
public class CommandSetSpawnpoint extends ServerCommandDelegate {
    public CommandSetSpawnpoint() {
        super("spawnpoint", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
