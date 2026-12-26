package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /recipe}: run by the modern command of the same name. */
public class RecipeCommand extends ServerCommandDelegate {
    public RecipeCommand() {
        super("recipe", 2);
    }
}
