package legacyconnector.v1_7_10.codechicken.nei.guihook;

import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;

/** The last of the slot click handlers: a click nobody took goes to the GUI's own slot click. */
public class DefaultSlotClickHandler implements IContainerSlotClickHandler {
    @Override
    public void beforeSlotClick(GuiContainer gui, int slotIndex, int button, Slot slot, int modifier) {
    }

    @Override
    public boolean handleSlotClick(GuiContainer gui, int slotIndex, int button, Slot slot, int modifier, boolean eventconsumed) {
        if (!eventconsumed) gui.mcc$handleMouseClick(slot, slotIndex, button, modifier);
        return true;
    }

    @Override
    public void afterSlotClick(GuiContainer gui, int slotIndex, int button, Slot slot, int modifier) {
    }
}
