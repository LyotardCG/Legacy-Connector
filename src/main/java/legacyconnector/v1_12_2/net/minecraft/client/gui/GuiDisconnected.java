package legacyconnector.v1_12_2.net.minecraft.client.gui;

import java.io.IOException;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;

/** The screen that says why a connection ended: a heading, the wrapped reason and a button back to the screen before. */
public class GuiDisconnected extends GuiScreen {
    private final String reason;
    private final ITextComponent message;
    private List<String> multilineMessage;
    private final GuiScreen parentScreen;
    private int textHeight;

    public GuiDisconnected(GuiScreen screen, String reasonLocalizationKey, ITextComponent chatComp) {
        this.parentScreen = screen;
        this.message = chatComp;
        this.reason = I18n.format(reasonLocalizationKey);
    }

    /** Escape does not close it. */
    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
    }

    @Override
    public void initGui() {
        buttonList.clear();
        multilineMessage = fontRenderer.listFormattedStringToWidth(message.getFormattedText(), width - 50);
        textHeight = multilineMessage.size() * fontRenderer.FONT_HEIGHT;
        int below = height / 2 + textHeight / 2 + fontRenderer.FONT_HEIGHT;
        buttonList.add(new GuiButton(0, width / 2 - 100, Math.min(below, height - 30), I18n.format("gui.toMenu")));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 0) mc.displayGuiScreen(parentScreen);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int top = height / 2 - textHeight / 2;
        drawCenteredString(fontRenderer, reason, width / 2, top - fontRenderer.FONT_HEIGHT * 2, 0xAAAAAA);
        if (multilineMessage != null) {
            for (String line : multilineMessage) {
                drawCenteredString(fontRenderer, line, width / 2, top, 0xFFFFFF);
                top += fontRenderer.FONT_HEIGHT;
            }
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
