package legacyconnector.v1_12_2.net.minecraft.client.gui.spectator;

import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;

/** One slot of the spectator menu. */
public interface ISpectatorMenuObject {
    void selectItem(SpectatorMenu menu);

    ITextComponent getSpectatorName();

    void renderIcon(float brightness, int alpha);

    boolean isEnabled();
}
