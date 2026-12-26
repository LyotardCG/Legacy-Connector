package legacyconnector.v1_12_2.net.minecraft.command.server;

/** {@code /summon}: run by the modern command of the same name. */
public class CommandSummon extends ServerCommandDelegate {
    public CommandSummon() {
        super("summon", 2);
    }
}
