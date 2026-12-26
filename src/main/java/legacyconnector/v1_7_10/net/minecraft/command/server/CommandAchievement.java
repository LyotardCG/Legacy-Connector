package legacyconnector.v1_7_10.net.minecraft.command.server;

/** {@code /achievement}, which the game no longer has (now {@code /advancement}): the modern parser says so. */
public class CommandAchievement extends ServerCommandDelegate {
    public CommandAchievement() {
        super("achievement", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 1;
    }
}
