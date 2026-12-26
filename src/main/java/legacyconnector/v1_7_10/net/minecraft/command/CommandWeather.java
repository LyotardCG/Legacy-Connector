package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /weather}: run by the modern command of the same name. */
public class CommandWeather extends ServerCommandDelegate {
    public CommandWeather() {
        super("weather", 2);
    }
}
