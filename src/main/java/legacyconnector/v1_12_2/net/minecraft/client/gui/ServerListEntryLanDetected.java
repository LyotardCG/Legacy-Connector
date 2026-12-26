package legacyconnector.v1_12_2.net.minecraft.client.gui;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.network.LanServerInfo;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;

/** A world found on the local network: a click selects it, a double click joins. */
public class ServerListEntryLanDetected implements GuiListExtended.IGuiListEntry {
    private final GuiMultiplayer screen;
    protected final Minecraft mc;
    protected final LanServerInfo serverData;
    private long lastClickTime;

    protected ServerListEntryLanDetected(GuiMultiplayer screenIn, LanServerInfo server) {
        this.screen = screenIn;
        this.serverData = server;
        this.mc = Minecraft.getMinecraft();
    }

    @Override
    public void drawEntry(int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected, float partialTicks) {
        FontRenderer font = mc.fontRenderer;
        if (font == null) return;
        font.drawString(I18n.format("lanServer.title"), x + 32 + 3, y + 1, 0xFFFFFF);
        font.drawString(serverData.getServerMotd(), x + 32 + 3, y + 12, 0x808080);
        boolean hidden = legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings.mcc$get$hideServerAddress(Minecraft.mcc$get$gameSettings(mc));
        font.drawString(hidden ? I18n.format("selectServer.hiddenAddress") : serverData.getServerIpPort(), x + 32 + 3, y + 12 + 11, 0x303030);
    }

    @Override
    public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY) {
        screen.selectServer(slotIndex);
        long now = Minecraft.getSystemTime();
        if (now - lastClickTime < 250L) screen.connectToSelected();
        lastClickTime = Minecraft.getSystemTime();
        return false;
    }

    @Override
    public void updatePosition(int slotIndex, int x, int y, float partialTicks) {
    }

    @Override
    public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY) {
    }

    public LanServerInfo getServerData() {
        return serverData;
    }
}
