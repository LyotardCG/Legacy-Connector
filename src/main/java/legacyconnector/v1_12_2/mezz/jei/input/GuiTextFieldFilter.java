package legacyconnector.v1_12_2.mezz.jei.input;

import java.awt.Rectangle;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay;

/**
 * JEI 4's (1.12.2) search field. The modern JEI's field is the one on the screen: this one has its place, text, focus and visibility, and
 * changing them here changes them there. It is not drawn.
 */
public class GuiTextFieldFilter extends legacyconnector.v1_12_2.net.minecraft.client.gui.GuiTextField {
    private static final int maxSearchLength = 128;
    /** Plugins read this one by reflection. */
    private final legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientFilter ingredientFilter;
    private boolean syncing;

    public GuiTextFieldFilter(int componentId, legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientFilter ingredientFilter) {
        super(componentId, null, 0, 0, 0, 0);
        setMaxStringLength(maxSearchLength);
        this.ingredientFilter = ingredientFilter;
    }

    /** Takes over what the modern field is now. */
    public void mcc$sync() {
        var field = Jei1122Overlay.searchField();
        if (field == null) return;
        syncing = true;
        try {
            updateBounds(new Rectangle(field.getX(), field.getY(), field.getWidth(), field.getHeight()));
            if (!field.getValue().equals(super.getText())) super.setText(field.getValue());
            if (field.isFocused() != super.isFocused()) super.setFocused(field.isFocused());
            super.setVisible(field.isVisible());
        } finally {
            syncing = false;
        }
    }

    public void updateBounds(Rectangle area) {
        this.x = area.x;
        this.y = area.y;
        this.width = area.width;
        this.height = area.height;
    }

    /** Shows the search text; JEI 4 also coloured it by whether anything was found, which the modern field does itself. */
    public void update() {
        String filterText = legacyconnector.v1_12_2.mezz.jei.config.Config.getFilterText();
        if (!filterText.equals(getText())) setText(filterText);
    }

    @Override
    public String getText() {
        var field = syncing ? null : Jei1122Overlay.searchField();
        return field == null ? super.getText() : field.getValue();
    }

    /** In JEI 4 the caller also set the filter; the modern field and its filter are one, so the text is searched for at once. */
    @Override
    public void setText(String text) {
        super.setText(text);
        if (!syncing) legacyconnector.v1_12_2.mezz.jei.config.Config.setFilterText(super.getText());
    }

    @Override
    public boolean isFocused() {
        var field = syncing ? null : Jei1122Overlay.searchField();
        return field == null ? super.isFocused() : field.isFocused();
    }

    @Override
    public void setFocused(boolean keyboardFocus) {
        super.setFocused(keyboardFocus);
        var field = syncing ? null : Jei1122Overlay.searchField();
        if (field != null && field.isFocused() != keyboardFocus) field.setFocused(keyboardFocus);
    }

    @Override
    public boolean getVisible() {
        var field = syncing ? null : Jei1122Overlay.searchField();
        return field == null ? super.getVisible() : field.isVisible();
    }

    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        var field = syncing ? null : Jei1122Overlay.searchField();
        if (field != null) field.setVisible(visible);
    }

    /** Whether the position is on the field (its right and lower edge included, as Forge's hover check had it). */
    public boolean isMouseOver(int mouseX, int mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    /** The room for the text: JEI 4 drew its own frame and left eight pixels for it. */
    @Override
    public int getWidth() {
        return width - 8;
    }

    @Override
    public boolean getEnableBackgroundDrawing() {
        return false;
    }
}
