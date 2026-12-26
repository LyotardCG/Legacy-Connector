package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /stats}, which the game no longer has (now {@code /execute store}): the modern parser says so. */
public class CommandStats extends ServerCommandDelegate {
    public CommandStats() {
        super("stats", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return args.length > 0 && "entity".equals(args[0]) && index == 1;
    }

    /** The objectives a command may write. */
    protected java.util.List<String> getObjectiveNames(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server) {
        java.util.List<String> names = new java.util.ArrayList<>();
        var m = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (m != null) for (var o : m.getScoreboard().getObjectives()) if (!o.getCriteria().isReadOnly()) names.add(o.getName());
        return names;
    }
}
