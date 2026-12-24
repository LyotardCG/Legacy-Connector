package legacyconnector.v1_20_1.net.minecraftforge.fml.loading;

import java.util.function.Consumer;
import org.apache.logging.log4j.message.Message;

/**
 * FML's {@code AdvancedLogMessageAdapter} (Forge 1.16 to 1.20.1, gone from NeoForge): a log4j message whose text a callback writes into a builder
 * when the message is formatted (a mod logs a long listing only when the level is enabled).
 */
public class AdvancedLogMessageAdapter implements Message {
    private final Consumer<StringBuilder> builder;

    public AdvancedLogMessageAdapter(Consumer<StringBuilder> builder) {
        this.builder = builder;
    }

    @Override
    public String getFormattedMessage() {
        StringBuilder out = new StringBuilder();
        builder.accept(out);
        return out.toString();
    }

    @Override
    public String getFormat() {
        return "";
    }

    @Override
    public Object[] getParameters() {
        return new Object[0];
    }

    @Override
    public Throwable getThrowable() {
        return null;
    }
}
