package legacyconnector.vb1_7_3.net.minecraft.server.command;

/** Beta's {@code ICommandListener}: who ran a command and gets its answers. */
public interface CommandOutput {
    void sendMessage(String message);

    String getName();
}
