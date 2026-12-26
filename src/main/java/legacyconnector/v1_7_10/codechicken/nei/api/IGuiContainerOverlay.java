package legacyconnector.v1_7_10.codechicken.nei.api;

import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;

/** A screen opened over another one (NEI's recipe screens): the machine or inventory screen it all started from. */
public interface IGuiContainerOverlay {
    GuiContainer getFirstScreen();
}
