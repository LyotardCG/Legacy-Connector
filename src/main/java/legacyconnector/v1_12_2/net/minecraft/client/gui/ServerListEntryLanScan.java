package legacyconnector.v1_12_2.net.minecraft.client.gui;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;

/** The row that says the local network is being searched, with its moving dots. */
public class ServerListEntryLanScan implements GuiListExtended.IGuiListEntry {
    private static final String[] DOTS = {"O o o", "o O o", "o o O", "o O o"};
    private final Minecraft mc = Minecraft.getMinecraft();

    @Override
    public void drawEntry(int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected, float partialTicks) {
        FontRenderer font = mc.fontRenderer;
        GuiScreen screen = Minecraft.mcc$get$currentScreen(mc);
        if (font == null || screen == null) return;
        int top = y + slotHeight / 2 - font.FONT_HEIGHT / 2;
        String text = I18n.format("lanServer.scanning");
        font.drawString(text, screen.width / 2 - font.getStringWidth(text) / 2, top, 0xFFFFFF);
        String dots = DOTS[(int) (Minecraft.getSystemTime() / 300L % 4L)];
        font.drawString(dots, screen.width / 2 - font.getStringWidth(dots) / 2, top + font.FONT_HEIGHT, 0x808080);
    }

    @Override
    public void updatePosition(int slotIndex, int x, int y, float partialTicks) {
    }

    @Override
    public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY) {
        return false;
    }

    @Override
    public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY) {
    }
}
