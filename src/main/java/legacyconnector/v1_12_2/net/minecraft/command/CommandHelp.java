package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;

/**
 * {@code /help}: the modern command lists the commands. A mod's subclass is asked for them as in 1.12.2 ({@link #getSortedPossibleCommands},
 * {@link #getCommandMap}) and its pages are written here; vanilla's joke answer to a command block is left out.
 */
public class CommandHelp extends ServerCommandDelegate {
    public CommandHelp() {
        super("help", 0);
    }

    @Override
    public java.util.List<String> getAliases() {
        return java.util.List.of("?");
    }

    /** The commands the sender may use, sorted by name (what {@code /help} lists page by page). */
    protected java.util.List<ICommand> getSortedPossibleCommands(ICommandSender sender, legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server) {
        java.util.List<ICommand> list = new java.util.ArrayList<>(mcc$server(server).getCommandManager().getPossibleCommands(sender));
        list.sort(java.util.Comparator.comparing(ICommand::getName));
        return list;
    }

    protected java.util.Map<String, ICommand> getCommandMap(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server) {
        return mcc$server(server).getCommandManager().getCommands();
    }

    /** A 1.8 mod's call of either method named no server. */
    private static legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer mcc$server(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server) {
        return server != null ? server : legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
    }

    private static final int PAGE = 7;

    @Override
    public void execute(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (getClass() == CommandHelp.class) {
            super.execute(server, sender, args);
            return;
        }
        java.util.List<ICommand> list = getSortedPossibleCommands(sender, server);
        int last = (list.size() - 1) / PAGE;
        int page;
        try {
            page = args.length == 0 ? 0 : parseInt(args[0], 1, last + 1) - 1;
        } catch (NumberInvalidException e) {
            ICommand named = getCommandMap(server).get(args[0]);
            if (named != null) throw new WrongUsageException(named.getUsage(sender));
            // a number out of range is reported as such, anything else is an unknown command
            if (legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper.getInt(args[0], -1) != -1
                    || legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper.getInt(args[0], -2) != -2) throw e;
            throw new CommandNotFoundException();
        }
        mcc$send(sender, new TextComponentTranslation("commands.help.header", page + 1, last + 1), TextFormatting.DARK_GREEN);
        for (ICommand command : list.subList(Math.min(page * PAGE, list.size()), Math.min((page + 1) * PAGE, list.size()))) {
            var line = new TextComponentTranslation(command.getUsage(sender));
            line.getStyle().setClickEvent(new legacyconnector.v1_12_2.net.minecraft.util.text.event.ClickEvent(
                    legacyconnector.v1_12_2.net.minecraft.util.text.event.ClickEvent.Action.SUGGEST_COMMAND, "/" + command.getName() + " "));
            sender.sendMessage(line);
        }
        if (page == 0) mcc$send(sender, new TextComponentTranslation("commands.help.footer"), TextFormatting.GREEN);
    }

    private static void mcc$send(ICommandSender sender, TextComponentTranslation text, TextFormatting color) {
        text.getStyle().setColor(color);
        sender.sendMessage(text);
    }

    @Override
    public java.util.List<String> getTabCompletions(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender, String[] args,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos targetPos) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, getCommandMap(server).keySet()) : java.util.Collections.emptyList();
    }
}
