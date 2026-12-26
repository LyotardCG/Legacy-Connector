package legacyconnector.v1_7_10.net.minecraft.command.server;

/** {@code /summon <entity> [x y z]}: run by the modern command of the same name. */
public class CommandSummon extends ServerCommandDelegate {
    public CommandSummon() {
        super("summon", 2);
    }

    /** The entity names the command knows. */
    protected String[] func_147182_d() {
        return ((java.util.Set<?>) legacyconnector.v1_7_10.net.minecraft.entity.EntityList.func_151515_b()).stream().map(String::valueOf).toArray(String[]::new);
    }
}
