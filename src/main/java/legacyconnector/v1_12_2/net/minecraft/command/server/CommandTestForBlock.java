package legacyconnector.v1_12_2.net.minecraft.command.server;

/** {@code /testforblock}, which the game no longer has (now {@code /execute if block}): the modern parser says so. */
public class CommandTestForBlock extends ServerCommandDelegate {
    public CommandTestForBlock() {
        super("testforblock", 2);
    }
}
