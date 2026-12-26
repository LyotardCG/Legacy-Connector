package legacyconnector.v1_7_10.net.minecraft.command.server;

/** {@code /msg <player> <message>}: run by the modern command of the same name. */
public class CommandMessage extends ServerCommandDelegate {
    public CommandMessage() {
        super("tell", 0);
    }

    @Override
    public java.util.List getCommandAliases() {
        return java.util.List.of("w", "msg");
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
