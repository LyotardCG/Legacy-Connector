package cofh.lib.gui;

import java.util.ArrayList;

/** Stand-in for CoFHLib's GuiBase (test fixture of CofhGuiTanksTest): the field the layer reads by reflection. */
public abstract class GuiBase {
    protected ArrayList<cofh.lib.gui.element.ElementBase> elements = new ArrayList<>();
}
