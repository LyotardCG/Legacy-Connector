package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /difficulty}: run by the modern command of the same name. */
public class CommandDifficulty extends ServerCommandDelegate {
    public CommandDifficulty() {
        super("difficulty", 2);
    }

    /** The difficulty an argument means: a number, a letter or a name. */
    protected legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty getDifficultyFromCommand(String text) throws CommandException, NumberInvalidException {
        return switch (text.toLowerCase(java.util.Locale.ROOT)) {
            case "peaceful", "p" -> legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty.PEACEFUL;
            case "easy", "e" -> legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty.EASY;
            case "normal", "n" -> legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty.NORMAL;
            case "hard", "h" -> legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty.HARD;
            default -> legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty.byId(parseInt(text, 0, 3));
        };
    }
}
