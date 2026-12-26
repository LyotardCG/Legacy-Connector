package legacyconnector.v1_7_10.codechicken.nei.config;

import java.awt.Rectangle;
import java.util.ArrayList;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen;

/**
 * NEI's options screen. The button that opened it was part of NEI's overlay, which the recipe viewer's replaces, so the layer never opens one: the
 * type is there for the options, which measure themselves by the row they sit in ({@link OptionScrollSlot}).
 */
public class GuiOptionList extends GuiScreen {
    protected final GuiScreen parent;
    protected final OptionList optionList;
    protected boolean world;
    protected OptionScrollSlot slot;

    public GuiOptionList(GuiScreen parent, OptionList optionList, boolean world) {
        this.parent = parent;
        this.optionList = optionList;
        this.world = world;
    }

    @Override
    public void initGui() {
        super.initGui();
        if (slot == null) addWidgets();
        slot.resize();
    }

    public void addWidgets() {
        slot = new OptionScrollSlot();
        for (Option o : optionList.optionList) {
            slot.options.add(o);
            o.onAdded(slot);
        }
    }

    /** Whether the options show the world's settings instead of the global ones. */
    public boolean worldConfig() {
        return world;
    }

    /** The scrolling list of the options: at most 320 wide, in the middle of the screen. */
    public class OptionScrollSlot {
        public ArrayList<Option> options = new ArrayList<>();
        public int x, y, width, height;

        public void resize() {
            width = Math.min(GuiOptionList.this.width - 80, 320);
            height = GuiOptionList.this.height - 50;
            x = (GuiOptionList.this.width - width) / 2;
            y = 20;
        }

        /** The list without its margins (4 above and below, 20 on the right for the scroll bar). */
        public Rectangle windowBounds() {
            return new Rectangle(x, y + 4, width - 20, height - 8);
        }

        /** The width an option has, beside the 24 pixels of the world button before it. */
        public int slotWidth() {
            return windowBounds().width - 24;
        }

        public int getSlotHeight(int slot) {
            return options.get(slot).getHeight() + 4;
        }

        public GuiOptionList getGui() {
            return GuiOptionList.this;
        }
    }
}
