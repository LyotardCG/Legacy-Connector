package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiNewChat;
import org.kylebeep.legacyconnector.v1_12_2.client.Chat1122;

/** A mod's chat window: keeps sent messages itself, leaves scrolling to the game's (as super.scroll does), and one of its methods fails. */
public class OwnChat1122 extends GuiNewChat {
    public final java.util.List<String> sent = new java.util.ArrayList<>();
    public int scrolled;

    public OwnChat1122() {
        super(null);
    }

    @Override
    public void addToSentMessages(String message) {
        sent.add(message);
    }

    @Override
    public void scroll(int amount) {
        Chat1122.gamePart(() -> scrolled += amount);
    }

    @Override
    public int getLineCount() {
        throw new IllegalStateException("the mod's own fault");
    }
}
