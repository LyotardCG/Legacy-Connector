package legacyconnector.v1_7_10.codechicken.nei.guihook;

import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;

/** Draw hooks of container GUIs. */
public interface IContainerDrawHandler {
    void onPreDraw(GuiContainer gui);

    void renderObjects(GuiContainer gui, int mousex, int mousey);

    void postRenderObjects(GuiContainer gui, int mousex, int mousey);

    /** Before the slot's item is drawn (GUI coordinates). */
    default void renderSlotUnderlay(GuiContainer gui, Slot slot) {
    }

    /** After the slot's item was drawn (GUI coordinates). */
    default void renderSlotOverlay(GuiContainer gui, Slot slot) {
    }
}
