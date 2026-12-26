package legacyconnector.v1_12_2.mezz.jei.gui.ingredients;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus;

/** JEI 4's (1.12.2) slots of one ingredient type. Mods read the helper, the renderer and the cycle offset by reflection to make slots of their own like these. */
public class GuiIngredientGroup<T> implements legacyconnector.v1_12_2.mezz.jei.api.gui.IGuiIngredientGroup<T> {
    private final Map<Integer, GuiIngredient<T>> guiIngredients = new TreeMap<>();
    private final legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType<T> ingredientType;
    private final legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<T> ingredientHelper;
    private final legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<T> ingredientRenderer;
    private final int cycleOffset;
    private legacyconnector.v1_12_2.mezz.jei.api.gui.ITooltipCallback<T> tooltipCallback;
    private IFocus<T> focus;

    public GuiIngredientGroup(legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType<T> ingredientType, IFocus<T> focus, int cycleOffset) {
        this.ingredientType = legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil.checkNotNull(ingredientType, "ingredientType");
        this.focus = checked(focus);
        this.cycleOffset = cycleOffset;
        // plugins also build one before or without JEI to match a recipe against a container; that needs neither
        var registry = legacyconnector.v1_12_2.mezz.jei.Internal.mcc$ingredientRegistry();
        this.ingredientHelper = registry == null ? null : registry.getIngredientHelper(ingredientType);
        this.ingredientRenderer = registry == null ? null : registry.getIngredientRenderer(ingredientType);
    }

    /** JEI 4 checked the focus and took a copy of a mod's own one; without a registry (see above) nothing can be asked about it. */
    private static <T> IFocus<T> checked(IFocus<T> focus) {
        return focus == null || legacyconnector.v1_12_2.mezz.jei.Internal.mcc$ingredientRegistry() == null ? focus : legacyconnector.v1_12_2.mezz.jei.gui.Focus.check(focus);
    }

    @Override
    public void init(int slotIndex, boolean input, int xPosition, int yPosition) {
        init(slotIndex, input, ingredientRenderer, xPosition, yPosition, 16, 16, 0, 0);
    }

    @Override
    public void init(int slotIndex, boolean input, legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<T> renderer, int xPosition, int yPosition,
            int width, int height, int xPadding, int yPadding) {
        guiIngredients.put(slotIndex, new GuiIngredient<>(slotIndex, input, renderer, ingredientHelper,
                new java.awt.Rectangle(xPosition, yPosition, width, height), xPadding, yPadding, cycleOffset));
    }

    /** JEI 4 filled the input slots with the recipe's inputs and the output slots with its outputs, each in slot order. */
    @Override
    public void set(legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredients ingredients) {
        if (ingredients == null) return;
        List<List<T>> inputs = ingredients.getInputs(ingredientType);
        List<List<T>> outputs = ingredients.getOutputs(ingredientType);
        int i = 0, o = 0;
        for (var e : new ArrayList<>(guiIngredients.entrySet())) {
            if (e.getValue().isInput()) {
                if (inputs != null && i < inputs.size()) set(e.getKey(), inputs.get(i));
                i++;
            } else {
                if (outputs != null && o < outputs.size()) set(e.getKey(), outputs.get(o));
                o++;
            }
        }
    }

    /** Fills a slot; a list with an ingredient of another type is reported and left out. JEI 4 failed with a null error on a slot that is not there; here nothing happens. */
    @Override
    public void set(int slotIndex, List<T> ingredients) {
        Class<? extends T> type = ingredientType.getIngredientClass();
        if (ingredients != null) for (Object ingredient : ingredients) {
            if (ingredient == null || type.isInstance(ingredient)) continue;
            legacyconnector.v1_12_2.mezz.jei.util.Log.get().error("Received wrong type of ingredient. Expected {}, got {}", type, ingredient.getClass(), new IllegalArgumentException());
            return;
        }
        var slot = guiIngredients.get(slotIndex);
        if (slot != null) slot.set(ingredients, focus);
    }

    @Override
    public void set(int slotIndex, T ingredient) {
        set(slotIndex, java.util.Collections.singletonList(ingredient));
    }

    @Override
    public void setBackground(int slotIndex, legacyconnector.v1_12_2.mezz.jei.api.gui.IDrawable background) {
        var slot = guiIngredients.get(slotIndex);
        if (slot != null) slot.setBackground(background);
    }

    @Override
    public void addTooltipCallback(legacyconnector.v1_12_2.mezz.jei.api.gui.ITooltipCallback<T> tooltipCallback) {
        this.tooltipCallback = tooltipCallback; // one for the group: a later one takes the place of an earlier one
    }

    @Override
    public Map<Integer, GuiIngredient<T>> getGuiIngredients() {
        return guiIngredients;
    }

    @Override
    public void setOverrideDisplayFocus(IFocus<T> focus) {
        this.focus = checked(focus);
    }

    /** The slot at the position, or null. */
    public GuiIngredient<T> getHoveredIngredient(int xOffset, int yOffset, int mouseX, int mouseY) {
        for (var slot : getGuiIngredients().values()) if (slot.isMouseOver(xOffset, yOffset, mouseX, mouseY)) return slot;
        return null;
    }

    /** Draws the slots, with the colour over the one under the mouse; that one gets the tooltip callback. */
    public void draw(legacyconnector.v1_12_2.net.minecraft.client.Minecraft minecraft, int xOffset, int yOffset, java.awt.Color highlightColor, int mouseX, int mouseY) {
        for (var slot : getGuiIngredients().values()) {
            slot.draw(minecraft, xOffset, yOffset);
            if (!slot.isMouseOver(xOffset, yOffset, mouseX, mouseY)) continue;
            slot.setTooltipCallback(tooltipCallback);
            slot.drawHighlight(minecraft, highlightColor, xOffset, yOffset);
        }
    }
}
