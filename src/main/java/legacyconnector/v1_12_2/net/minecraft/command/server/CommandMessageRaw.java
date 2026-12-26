package legacyconnector.v1_12_2.net.minecraft.command.server;

/** {@code /tellraw}: run by the modern command of the same name. */
public class CommandMessageRaw extends ServerCommandDelegate {
    public CommandMessageRaw() {
        super("tellraw", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
