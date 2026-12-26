package legacyconnector.v1_7_10.codechicken.nei.config;

import java.awt.Rectangle;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;

/** An option with a button: an optional text before it, the button's own text and a tooltip, each a translation key below the option's list. */
public abstract class OptionButton extends Option {
    public final String prefix;
    public final String text;
    public final String tooltip;
    private boolean isEnabled = true;

    public OptionButton(String name, String prefix, String text, String tooltip) {
        super(name);
        this.prefix = prefix;
        this.text = text;
        this.tooltip = tooltip;
    }

    public OptionButton(String prefix, String text, String tooltip) {
        this(text, prefix, text, tooltip);
    }

    public OptionButton(String name) {
        this(null, name, name + ".tip");
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public void setEnabled(boolean b) {
        isEnabled = b;
    }

    /** The whole row, or its right end (at least 60 wide) beside a prefix. */
    public Rectangle buttonSize() {
        if (getPrefix() == null) return new Rectangle(0, 0, slot.slotWidth(), 20);
        int width = Math.max(60, GuiDraw.getStringWidth(getButtonText()));
        return new Rectangle(slot.slotWidth() - width, 0, width, 20);
    }

    /** The translation, or null when there is none. */
    private String translated(String key) {
        if (key == null) return null;
        String s = translateN(key);
        return s.equals(namespaced(key)) ? null : s;
    }

    public String getPrefix() {
        return translated(prefix);
    }

    public String getButtonText() {
        return translateN(name);
    }

    public String getTooltip() {
        return translated(tooltip);
    }

    public boolean pointInside(int mx, int my) {
        return buttonSize().contains(mx, my);
    }

    @Override
    public void mouseClicked(int x, int y, int button) {
        if (pointInside(x, y) && onClick(button)) playClickSound();
    }

    public boolean onClick(int button) {
        return false;
    }

    @Override
    public List<String> handleTooltip(int mx, int my, List<String> currenttip) {
        String tip = getTooltip();
        if (tip != null) currenttip.add(tip);
        return currenttip;
    }
}
