package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /worldborder}: run by the modern command of the same name. */
public class CommandWorldBorder extends ServerCommandDelegate {
    public CommandWorldBorder() {
        super("worldborder", 2);
    }

    protected legacyconnector.v1_12_2.net.minecraft.world.border.WorldBorder getWorldBorder(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server) {
        var m = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return legacyconnector.v1_12_2.net.minecraft.world.border.WorldBorder.mcc$of(m == null ? null : m.overworld().getWorldBorder());
    }
}
