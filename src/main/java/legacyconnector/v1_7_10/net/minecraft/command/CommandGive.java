package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /give <player> <item> [count] [damage] [tag]}: run by the modern command, the old item arguments translated. */
public class CommandGive extends ServerCommandDelegate {
    public CommandGive() {
        super("give", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length < 2) throw new WrongUsageException("commands.give.usage");
        super.processCommand(sender, args);
    }

    protected String[] getPlayers() {
        return mcc$players();
    }
}
