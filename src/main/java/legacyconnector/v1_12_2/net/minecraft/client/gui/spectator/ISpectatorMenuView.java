package legacyconnector.v1_12_2.net.minecraft.client.gui.spectator;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;

/** One page of choices of the spectator menu, with the line shown while none is chosen. */
public interface ISpectatorMenuView {
    List<ISpectatorMenuObject> getItems();

    ITextComponent getPrompt();
}
