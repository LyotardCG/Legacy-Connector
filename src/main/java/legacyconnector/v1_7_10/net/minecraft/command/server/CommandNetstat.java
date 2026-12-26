package legacyconnector.v1_7_10.net.minecraft.command.server;

/** {@code /netstat}, which the game no longer has (nothing took its place): the modern parser says so. */
public class CommandNetstat extends ServerCommandDelegate {
    public CommandNetstat() {
        super("netstat", 0);
    }
}
