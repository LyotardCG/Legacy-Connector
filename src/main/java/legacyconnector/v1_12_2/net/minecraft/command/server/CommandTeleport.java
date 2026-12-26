package legacyconnector.v1_12_2.net.minecraft.command.server;

/** {@code /teleport}: run by the modern command of the same name. */
public class CommandTeleport extends ServerCommandDelegate {
    public CommandTeleport() {
        super("teleport", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
