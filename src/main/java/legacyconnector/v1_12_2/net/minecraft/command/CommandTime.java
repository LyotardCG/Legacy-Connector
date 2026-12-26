package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /time}: run by the modern command of the same name. */
public class CommandTime extends ServerCommandDelegate {
    public CommandTime() {
        super("time", 2);
    }

    protected void setAllWorldTimes(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, int time) {
        for (var world : legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer.mcc$get$worlds(server)) world.setWorldTime(time);
    }

    protected void incrementAllWorldTimes(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, int amount) {
        for (var world : legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer.mcc$get$worlds(server)) world.setWorldTime(world.getWorldTime() + amount);
    }
}
