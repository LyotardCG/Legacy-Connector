package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /testforblocks}, which the game no longer has (now {@code /execute if blocks}): the modern parser says so. */
public class CommandCompare extends ServerCommandDelegate {
    public CommandCompare() {
        super("testforblocks", 2);
    }
}
