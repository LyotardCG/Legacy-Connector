package legacyconnector.v1_7_10.codechicken.nei.api;

import java.util.HashSet;
import java.util.LinkedList;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainerCreative;

/** What NEI knows about GUIs. */
public class GuiInfo {
    /** The registered GUI handlers (the layer asks its own copy, see {@code NeiBridge.registerGuiHandler}). */
    public static LinkedList<INEIGuiHandler> guiHandlers = new LinkedList<>();
    /**
     * GUIs that handle their slots themselves: NEI did not start dragging a stack out of its item panel over them. The recipe viewer's list does
     * its own dragging and asks its own handlers, so the set is only kept for the mods that read and fill it.
     */
    public static HashSet<Class<? extends GuiContainer>> customSlotGuis = new HashSet<>();

    static {
        customSlotGuis.add(GuiContainerCreative.class);
    }

    public static boolean hasCustomSlots(GuiContainer gui) {
        return customSlotGuis.contains(gui.getClass());
    }
}
