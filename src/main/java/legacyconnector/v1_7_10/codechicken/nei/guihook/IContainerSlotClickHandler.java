package legacyconnector.v1_7_10.codechicken.nei.guihook;

import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;

/** Slot clicks of container GUIs, see {@link GuiContainerManager#handleMouseClick}. {@code modifier} is the click mode (0 pickup, 1 quick move, ...). */
public interface IContainerSlotClickHandler {
    void beforeSlotClick(GuiContainer gui, int slotIndex, int button, Slot slot, int modifier);

    /** @return whether the click is done with (by this handler or an earlier one, {@code eventconsumed}) */
    boolean handleSlotClick(GuiContainer gui, int slotIndex, int button, Slot slot, int modifier, boolean eventconsumed);

    void afterSlotClick(GuiContainer gui, int slotIndex, int button, Slot slot, int modifier);
}
