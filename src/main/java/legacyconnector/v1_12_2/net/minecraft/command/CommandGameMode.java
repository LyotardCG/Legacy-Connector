package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /gamemode}: run by the modern command of the same name. */
public class CommandGameMode extends ServerCommandDelegate {
    public CommandGameMode() {
        super("gamemode", 2);
    }

    CommandGameMode(String name) {
        super(name, 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 1;
    }

    /** The mode an argument means: a number, a letter or a name. */
    protected legacyconnector.v1_12_2.net.minecraft.world.GameType getGameModeFromCommand(ICommandSender sender, String text) throws CommandException, NumberInvalidException {
        var mode = legacyconnector.v1_12_2.net.minecraft.world.GameType.parseGameTypeWithDefault(text, legacyconnector.v1_12_2.net.minecraft.world.GameType.NOT_SET);
        return mode != legacyconnector.v1_12_2.net.minecraft.world.GameType.NOT_SET ? mode : legacyconnector.v1_12_2.net.minecraft.world.GameType.getByID(parseInt(text, 0, legacyconnector.v1_12_2.net.minecraft.world.GameType.values().length - 2));
    }

    @Override
    public java.util.List<String> getTabCompletions(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender, String[] args,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos targetPos) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "survival", "creative", "adventure", "spectator")
                : super.getTabCompletions(server, sender, args, targetPos);
    }
}
