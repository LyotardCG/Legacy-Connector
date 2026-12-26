package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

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
    public void execute(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length < 2) throw new WrongUsageException("commands.give.usage");
        super.execute(server, sender, args);
    }
}
