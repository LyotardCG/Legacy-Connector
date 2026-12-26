package legacyconnector.v1_7_10.net.minecraft.command.server;

/** {@code /testfor}, which the game no longer has (now {@code /execute if entity}): the modern parser says so. */
public class CommandTestFor extends ServerCommandDelegate {
    public CommandTestFor() {
        super("testfor", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
