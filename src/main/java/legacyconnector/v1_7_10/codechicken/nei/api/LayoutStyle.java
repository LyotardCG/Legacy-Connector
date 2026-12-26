package legacyconnector.v1_7_10.codechicken.nei.api;

import legacyconnector.v1_7_10.codechicken.nei.Button;
import legacyconnector.v1_7_10.codechicken.nei.VisiblityData;
import legacyconnector.v1_7_10.codechicken.nei.guihook.GuiContainerManager;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;

/** How NEI's overlay is laid out and drawn. The recipe viewer does that, so a registered style is found again but never asked to draw. */
public abstract class LayoutStyle {
    public abstract void init();

    public abstract void reset();

    public abstract void layout(GuiContainer gui, VisiblityData visiblity);

    public abstract String getName();

    public void drawBackground(GuiContainerManager gui) {
    }

    public abstract void drawButton(Button button, int mousex, int mousey);

    public abstract void drawSubsetTag(String text, int x, int y, int w, int h, int state, boolean mouseover);
}
