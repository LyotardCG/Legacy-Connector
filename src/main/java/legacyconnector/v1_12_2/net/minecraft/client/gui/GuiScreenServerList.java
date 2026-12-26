package legacyconnector.v1_12_2.net.minecraft.client.gui;

import legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.org.lwjgl.input.Keyboard;

/** "Direct connect": asks for an address, writes it into the given entry and tells the parent ({@code confirmClicked(result, 0)}). */
public class GuiScreenServerList extends GuiScreen implements MccParented {
    private final GuiScreen lastScreen;
    private final ServerData serverData;
    private GuiTextField ipEdit;

    public GuiScreenServerList(GuiScreen lastScreenIn, ServerData serverDataIn) {
        this.lastScreen = lastScreenIn;
        this.serverData = serverDataIn;
    }

    @Override
    public void updateScreen() {
        ipEdit.updateCursorCounter();
    }

    /** The address typed last is the modern game's own setting (1.12: GameSettings.lastServer). */
    private static net.minecraft.client.Options options() {
        return net.minecraft.client.Minecraft.getInstance().options;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        buttonList.add(new GuiButton(0, width / 2 - 100, height / 4 + 96 + 12, I18n.format("selectServer.select")));
        buttonList.add(new GuiButton(1, width / 2 - 100, height / 4 + 120 + 12, I18n.format("gui.cancel")));
        ipEdit = new GuiTextField(2, fontRenderer, width / 2 - 100, 116, 200, 20);
        ipEdit.setMaxStringLength(128);
        ipEdit.setFocused(true);
        ipEdit.setText(options().lastMpIp);
        enableJoin();
    }

    private void enableJoin() {
        String address = ipEdit.getText();
        buttonList.get(0).enabled = !address.isEmpty() && address.split(":").length > 0;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        options().lastMpIp = ipEdit.getText();
        options().save();
    }

    @Override
    protected void actionPerformed(GuiButton button) throws java.io.IOException {
        if (!button.enabled) return;
        if (button.id == 1) {
            lastScreen.confirmClicked(false, 0);
        } else if (button.id == 0) {
            serverData.serverIP = ipEdit.getText();
            lastScreen.confirmClicked(true, 0);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws java.io.IOException {
        if (ipEdit.textboxKeyTyped(typedChar, keyCode)) {
            enableJoin();
        } else if (keyCode == 28 || keyCode == 156) {
            actionPerformed(buttonList.get(0));
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        ipEdit.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, I18n.format("selectServer.direct"), width / 2, 20, 0xFFFFFF);
        drawString(fontRenderer, I18n.format("addServer.enterIp"), width / 2 - 100, 100, 0xA0A0A0);
        ipEdit.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public GuiScreen mcc$parent() {
        return lastScreen;
    }
}
