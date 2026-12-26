package legacyconnector.v1_12_2.net.minecraft.command.server;

/** {@code /msg <player> <message>}: run by the modern command of the same name. */
public class CommandMessage extends ServerCommandDelegate {
    public CommandMessage() {
        super("tell", 0);
    }

    @Override
    public java.util.List<String> getAliases() {
        return java.util.List.of("w", "msg");
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
