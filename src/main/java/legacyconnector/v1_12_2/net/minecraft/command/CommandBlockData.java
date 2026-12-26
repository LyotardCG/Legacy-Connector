package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /blockdata}, which the game no longer has (now {@code /data merge block}): the modern parser says so. */
public class CommandBlockData extends ServerCommandDelegate {
    public CommandBlockData() {
        super("blockdata", 2);
    }
}
