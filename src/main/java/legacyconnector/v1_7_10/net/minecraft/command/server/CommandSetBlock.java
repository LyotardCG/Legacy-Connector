package legacyconnector.v1_7_10.net.minecraft.command.server;

/** {@code /setblock}: run by the modern command of the same name. */
public class CommandSetBlock extends ServerCommandDelegate {
    public CommandSetBlock() {
        super("setblock", 2);
    }
}
