package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.client.gui.inventory.GuiContainer;

/** A container screen with a panel of 20 pixels at its left side. */
public class SidePanelGui extends GuiContainer {
    public SidePanelGui() {
        super(null);
    }

    @Override
    public void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {}

    @Override
    public boolean hasClickedOutside(int mouseX, int mouseY, int left, int top) {
        return super.hasClickedOutside(mouseX, mouseY, left, top) && !(mouseX >= left - 20 && mouseX < left && mouseY >= top);
    }
}
