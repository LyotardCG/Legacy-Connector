package legacyconnector.v1_7_10.net.minecraft.command.server;

/** {@code /say}: run by the modern command of the same name. */
public class CommandBroadcast extends ServerCommandDelegate {
    public CommandBroadcast() {
        super("say", 1);
    }
}
