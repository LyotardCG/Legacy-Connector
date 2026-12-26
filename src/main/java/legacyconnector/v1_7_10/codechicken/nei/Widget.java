package legacyconnector.v1_7_10.codechicken.nei;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/**
 * A control of NEI's overlay (item panel, search field, buttons). The recipe viewer draws an overlay of its own, so the layer never draws or
 * clicks one: the methods are there for the mods that call or override them. {@code draw} was abstract in NEI and does nothing here.
 */
public abstract class Widget {
    public int x;
    public int y;
    public int z;
    public int w;
    public int h;

    public void draw(int mousex, int mousey) {
    }

    public void postDraw(int mx, int my) {
    }

    public boolean handleClick(int mx, int my, int button) {
        return true;
    }

    public void onGuiClick(int mx, int my) {
    }

    public void mouseUp(int mx, int my, int button) {
    }

    public boolean handleKeyPress(int keyID, char keyChar) {
        return false;
    }

    public void lastKeyTyped(int keyID, char keyChar) {
    }

    public boolean handleClickExt(int mx, int my, int button) {
        return false;
    }

    public boolean onMouseWheel(int i, int mx, int my) {
        return false;
    }

    public void update() {
    }

    public Rectangle4i bounds() {
        return new Rectangle4i(x, y, w, h);
    }

    public boolean contains(int px, int py) {
        return bounds().contains(px, py);
    }

    public ItemStack getStackMouseOver(int mx, int my) {
        return null;
    }

    public void mouseDragged(int mx, int my, int button, long heldTime) {
    }

    public List<String> handleTooltip(int mx, int my, List<String> tooltip) {
        return tooltip;
    }

    public void loseFocus() {
    }

    public void gainFocus() {
    }
}
