package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /toggledownfall}: rain on or off. */
public class CommandToggleDownfall extends ServerCommandDelegate {
    public CommandToggleDownfall() {
        super("toggledownfall", 2);
    }

    /** Rain on or off in every world. */
    protected void toggleRainfall(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server) {
        var m = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (m == null) return;
        var data = m.getWorldData().overworldData();
        data.setRaining(!data.isRaining());
    }

    /** The game has no such command any more: its {@code /weather} with the other weather. */
    @Override
    public String mcc$line(String[] args) {
        var m = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return m != null && m.getWorldData().overworldData().isRaining() ? "weather clear" : "weather rain";
    }
}
