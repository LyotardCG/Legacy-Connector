package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /locate <structure>}: run by the modern command, 1.12's structure names translated ({@code OldCommandLine}). */
public class CommandLocate extends ServerCommandDelegate {
    public CommandLocate() {
        super("locate", 2);
    }

    @Override
    public void execute(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length != 1) throw new WrongUsageException("commands.locate.usage");
        super.execute(server, sender, args);
    }

    @Override
    public java.util.List<String> getTabCompletions(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender, String[] args,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos targetPos) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "Stronghold", "Monument", "Village", "Mansion", "EndCity", "Fortress", "Temple", "Mineshaft")
                : java.util.Collections.emptyList();
    }
}
