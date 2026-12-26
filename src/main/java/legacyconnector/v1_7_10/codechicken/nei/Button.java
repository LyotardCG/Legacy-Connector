package legacyconnector.v1_7_10.codechicken.nei;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;

/** A button of NEI's overlay, drawn by the layout style. The recipe viewer has its own overlay, so none is on screen. */
public abstract class Button extends Widget {
    public String label;
    public Image icon;
    public int state;

    public Button(String label) {
        this.label = label;
    }

    public Button() {
        this("");
    }

    public int contentWidth() {
        Image image = getRenderIcon();
        return image == null ? GuiDraw.getStringWidth(label) : image.width;
    }

    @Override
    public void draw(int mousex, int mousey) {
        LayoutManager.getLayoutStyle().drawButton(this, mousex, mousey);
    }

    @Override
    public boolean handleClick(int mx, int my, int button) {
        if ((button == 0 || button == 1) && onButtonPress(button == 1)) NEIClientUtils.playClickSound();
        return true;
    }

    public abstract boolean onButtonPress(boolean rightclick);

    public Image getRenderIcon() {
        return icon;
    }

    @Override
    public List<String> handleTooltip(int mx, int my, List<String> tooltip) {
        String tip = contains(mx, my) ? getButtonTip() : null;
        if (tip != null) tooltip.add(tip);
        return tooltip;
    }

    public String getButtonTip() {
        return null;
    }

    public String getRenderLabel() {
        return label;
    }
}
