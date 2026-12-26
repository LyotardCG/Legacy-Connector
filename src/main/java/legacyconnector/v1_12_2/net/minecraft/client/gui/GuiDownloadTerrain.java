package legacyconnector.v1_12_2.net.minecraft.client.gui;

import legacyconnector.v1_12_2.net.minecraft.client.network.NetHandlerPlayClient;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;

/**
 * The "Downloading terrain" screen. The modern game shows its own (ReceivingLevelScreen) and takes it away itself once the level is there;
 * that one is not announced as this class: a screen put in its place would stay, because nothing closes it (1.12's position packet did).
 * A mod that shows this screen gets the modern one, which closes when the chunk around the player has come. Only a mod's subclass is drawn as
 * it is, and closes when the mod closes it.
 */
public class GuiDownloadTerrain extends GuiScreen {
    /** Up to 1.11.2 the screen was built with the connection and ignored the keyboard; 1.12's has neither. */
    private final NetHandlerPlayClient connection;
    private final boolean ignoresKeys;

    public GuiDownloadTerrain() {
        this.connection = null;
        this.ignoresKeys = false;
    }

    /**
     * 1.11.2 and older. That screen sent an empty keep-alive every 20 ticks. The modern game answers the server's keep-alives itself, whatever
     * screen is open, and a modern server disconnects a client that sends one it was not asked for: nothing is sent.
     */
    public GuiDownloadTerrain(NetHandlerPlayClient netHandler) {
        this.connection = netHandler;
        this.ignoresKeys = true;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws java.io.IOException {
        if (!ignoresKeys) super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void initGui() {
        buttonList.clear();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawBackground(0);
        drawCenteredString(fontRenderer, I18n.format("multiplayer.downloadingTerrain"), width / 2, height / 2 - 50, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
