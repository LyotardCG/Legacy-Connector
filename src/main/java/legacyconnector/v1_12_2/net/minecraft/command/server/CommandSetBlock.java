package legacyconnector.v1_12_2.net.minecraft.command.server;

/** {@code /setblock}: run by the modern command of the same name. */
public class CommandSetBlock extends ServerCommandDelegate {
    public CommandSetBlock() {
        super("setblock", 2);
    }
}
