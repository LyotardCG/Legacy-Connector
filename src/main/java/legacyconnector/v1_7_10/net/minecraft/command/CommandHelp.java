package legacyconnector.v1_7_10.net.minecraft.command;

/** The /help command. The modern game provides its own; this exists for mods that subclass or name it. */
public class CommandHelp extends legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate {
    public CommandHelp() {
        super("help", 0);
    }

    @Override
    public java.util.List getCommandAliases() {
        return java.util.List.of("?");
    }

    /** The commands the sender may use, sorted by name (what {@code /help} lists page by page). */
    protected java.util.List getSortedPossibleCommands(ICommandSender sender) {
        legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer server = legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer.getServer();
        ICommandManager manager = server == null ? null : server.getCommandManager();
        java.util.List list = manager == null ? new java.util.ArrayList() : new java.util.ArrayList(manager.getPossibleCommands(sender));
        java.util.Collections.sort(list, (a, b) -> ((ICommand) a).getCommandName().compareTo(((ICommand) b).getCommandName()));
        return list;
    }

    /** The commands the server's command manager knows, by name (1.7.10 listed them from here). */
    protected java.util.Map getCommands() {
        legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer server = legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer.getServer();
        ICommandManager manager = server == null ? null : server.getCommandManager();
        return manager == null ? new java.util.HashMap() : manager.getCommands();
    }
}
