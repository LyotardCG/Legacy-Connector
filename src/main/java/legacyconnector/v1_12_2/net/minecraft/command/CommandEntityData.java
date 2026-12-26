package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /entitydata}, which the game no longer has (now {@code /data merge entity}): the modern parser says so. */
public class CommandEntityData extends ServerCommandDelegate {
    public CommandEntityData() {
        super("entitydata", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
