package legacyconnector.vb1_7_3.net.minecraft.client.gui.hud;

/** Beta 1.7.3 {@code GuiIngame}, a {@code Gui} (mods draw with its fills and gradients); original chat calls target the player participating in the current legacy callback. */
public class InGameHud extends legacyconnector.vb1_7_3.net.minecraft.client.gui.DrawContext {
    public void setRecordPlayingOverlay(String name){org.kylepitcock.legacyconnector.vb1_7_3.HudOverlayB173.record(name);}
    public void addChatMessage(String message){var player=legacyconnector.vb1_7_3.net.minecraft.client.Minecraft.mcc$get$player(legacyconnector.vb1_7_3.net.minecraft.client.Minecraft.mcc$instance());if(player!=null)player.sendMessage(message);}
}
