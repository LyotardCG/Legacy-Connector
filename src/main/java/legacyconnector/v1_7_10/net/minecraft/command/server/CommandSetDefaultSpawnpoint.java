package legacyconnector.v1_7_10.net.minecraft.command.server;

/** {@code /setworldspawn}: run by the modern command of the same name. */
public class CommandSetDefaultSpawnpoint extends ServerCommandDelegate {
    public CommandSetDefaultSpawnpoint() {
        super("setworldspawn", 2);
    }
}
