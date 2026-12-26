package legacyconnector.v1_12_2.net.minecraft.client.gui;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;

/** The F3 screen: {@link #renderDebugInfo} draws the modern game's, into the current GUI. */
public class GuiOverlayDebug extends Gui {
    private final Minecraft mc;

    public GuiOverlayDebug(Minecraft mc) {
        this.mc = mc;
    }

    /** Whoever draws it asks {@code gameSettings.showDebugInfo} before, as 1.12's HUD did. */
    public void renderDebugInfo(ScaledResolution scaledResolutionIn) {
        var gui = org.kylebeep.legacyconnector.v1_7_10.client.RenderContext.gui();
        var game = net.minecraft.client.Minecraft.getInstance();
        if (gui != null && game.player != null && game.level != null) new net.minecraft.client.gui.components.DebugScreenOverlay(game).render(gui);
    }
}
