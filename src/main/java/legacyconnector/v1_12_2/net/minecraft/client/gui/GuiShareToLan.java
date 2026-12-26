package legacyconnector.v1_12_2.net.minecraft.client.gui;

import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation;
import legacyconnector.v1_12_2.net.minecraft.world.GameType;

/** The "Open to LAN" screen. Displaying it shows the modern one; mods' subclasses are legacy screens built on this one. */
public class GuiShareToLan extends GuiScreen implements MccParented {
    // the first declared field: mods read the parent by its place
    private final GuiScreen lastScreen;
    private GuiButton allowCheatsButton;
    private GuiButton gameModeButton;
    private String gameMode = "survival";
    private boolean allowCheats;

    public GuiShareToLan(GuiScreen lastScreenIn) {
        this.lastScreen = lastScreenIn;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        buttonList.add(new GuiButton(101, width / 2 - 155, height - 28, 150, 20, I18n.format("lanServer.start")));
        buttonList.add(new GuiButton(102, width / 2 + 5, height - 28, 150, 20, I18n.format("gui.cancel")));
        gameModeButton = new GuiButton(104, width / 2 - 155, 100, 150, 20, I18n.format("selectWorld.gameMode"));
        buttonList.add(gameModeButton);
        allowCheatsButton = new GuiButton(103, width / 2 + 5, 100, 150, 20, I18n.format("selectWorld.allowCommands"));
        buttonList.add(allowCheatsButton);
        updateDisplayNames();
    }

    private void updateDisplayNames() {
        gameModeButton.displayString = I18n.format("selectWorld.gameMode") + ": " + I18n.format("selectWorld.gameMode." + gameMode);
        String cheats = I18n.format("selectWorld.allowCommands");
        // the text ended with the colon itself in 1.12
        allowCheatsButton.displayString = (cheats.endsWith(":") ? cheats : cheats + ":") + " " + I18n.format(allowCheats ? "options.on" : "options.off");
    }

    @Override
    protected void actionPerformed(GuiButton button) throws java.io.IOException {
        switch (button.id) {
            case 102 -> mc.displayGuiScreen(lastScreen);
            case 104 -> {
                gameMode = switch (gameMode) {
                    case "spectator" -> "creative";
                    case "creative" -> "adventure";
                    case "adventure" -> "survival";
                    default -> "spectator";
                };
                updateDisplayNames();
            }
            case 103 -> {
                allowCheats = !allowCheats;
                updateDisplayNames();
            }
            case 101 -> {
                mc.displayGuiScreen(null);
                var server = mc.getIntegratedServer();
                String port = server == null ? null : server.shareToLAN(GameType.getByName(gameMode), allowCheats);
                ITextComponent answer = port != null ? new TextComponentTranslation("commands.publish.started", port)
                        : new TextComponentString("commands.publish.failed");
                mc.ingameGUI.getChatGUI().printChatMessage(answer);
            }
            default -> { }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, I18n.format("lanServer.title"), width / 2, 50, 0xFFFFFF);
        drawCenteredString(fontRenderer, I18n.format("lanServer.otherPlayers"), width / 2, 82, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /** The modern screen's two setting buttons as handlers see them (the stand-in of that screen does not run {@link #initGui}). */
    public void mcc$settingButtons(GuiButton gameMode, GuiButton allowCheats) {
        this.gameModeButton = gameMode;
        this.allowCheatsButton = allowCheats;
    }

    @Override
    public GuiScreen mcc$parent() {
        return lastScreen;
    }
}
