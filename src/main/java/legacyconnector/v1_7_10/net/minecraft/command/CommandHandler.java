package legacyconnector.v1_7_10.net.minecraft.command;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CommandBridge1710;

/** Command registry of a server view: registering adds the command to the modern dispatcher. */
public class CommandHandler implements ICommandManager {
    /** Commands registered before a server exists (mods do it in init); registered when the server starts. */
    private static final List<ICommand> PENDING = new ArrayList<>();
    private final Map<String, ICommand> commands = new LinkedHashMap<>();
    /** 1.7.10's set of the registered commands (mods that replace a command remove it from both by reflection). */
    private final java.util.Set<ICommand> commandSet = new java.util.LinkedHashSet<>();
    /** The game's own commands as mods look them up: the modern dispatcher has them already. */
    private final java.util.Set<ICommand> mcc$views = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private final net.minecraft.server.MinecraftServer mcc$server;

    public CommandHandler() {
        this(null);
    }

    public CommandHandler(net.minecraft.server.MinecraftServer server) {
        this.mcc$server = server;
    }

    public ICommand registerCommand(ICommand command) {
        mcc$add(command);
        if (mcc$views.contains(command)) return command; // put back by a mod that rebuilt the map
        if (mcc$server != null) CommandBridge1710.register(mcc$server, command);
        else synchronized (PENDING) {
            PENDING.add(command);
        }
        return command;
    }

    private void mcc$add(ICommand command) {
        commands.put(command.getCommandName(), command);
        commandSet.add(command);
        List<?> aliases = command.getCommandAliases();
        if (aliases != null) for (Object alias : aliases) commands.put(String.valueOf(alias), command);
    }

    protected final void mcc$addView(ICommand command) {
        mcc$views.add(command);
        mcc$add(command);
    }

    public static void mcc$flushPending(net.minecraft.server.MinecraftServer server) {
        List<ICommand> todo;
        synchronized (PENDING) {
            todo = new ArrayList<>(PENDING);
            PENDING.clear();
        }
        for (ICommand c : todo) CommandBridge1710.register(server, c);
    }

    @Override
    public int executeCommand(ICommandSender sender, String command) {
        String line = command.startsWith("/") ? command.substring(1) : command;
        String[] parts = line.trim().split(" +");
        ICommand c = commands.get(parts[0]);
        if (mcc$server != null && (c == null || mcc$views.contains(c))) { // the game's or another mod's
            return org.kylebeep.legacyconnector.v1_7_10.bridge.OldCommands1710.run(mcc$server, sender,
                    c instanceof CommandToggleDownfall t ? t.mcc$line(new String[0]) : line.trim());
        }
        if (c == null || !c.canCommandSenderUseCommand(sender)) return 0;
        String[] args = new String[parts.length - 1];
        System.arraycopy(parts, 1, args, 0, args.length);
        c.processCommand(sender, args);
        return 1;
    }

    @Override
    public List getPossibleCommands(ICommandSender sender, String prefix) {
        List<String> out = new ArrayList<>();
        for (var e : commands.entrySet()) if (e.getKey().startsWith(prefix) && (sender == null || e.getValue().canCommandSenderUseCommand(sender))) out.add(e.getKey());
        return out;
    }

    @Override
    public List getPossibleCommands(ICommandSender sender) {
        List<ICommand> out = new ArrayList<>();
        for (ICommand c : commandSet) if (sender == null || c.canCommandSenderUseCommand(sender)) out.add(c);
        return out;
    }

    @Override
    public Map getCommands() {
        return commands;
    }
}
