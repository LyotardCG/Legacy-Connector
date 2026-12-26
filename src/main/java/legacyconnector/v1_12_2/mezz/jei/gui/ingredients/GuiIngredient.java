package legacyconnector.v1_12_2.mezz.jei.gui.ingredients;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus;
import legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;

/**
 * JEI 4's (1.12.2) slot of a recipe layout: its place, whether it is an input, and the ingredients it cycles through. Mods extend it for slots
 * they place and draw themselves (a scrolling list of outputs).
 */
public class GuiIngredient<T> extends legacyconnector.v1_12_2.net.minecraft.client.gui.Gui implements legacyconnector.v1_12_2.mezz.jei.api.gui.IGuiIngredient<T> {
    /** JEI 4 stopped looking for shown ingredients of a slot past this many. */
    private static final int MAX_DISPLAYED = 100;
    private final int slotIndex;
    private final boolean input;
    private final Rectangle rect;
    private final int xPadding;
    private final int yPadding;
    private final CycleTimer cycleTimer;
    private final List<T> displayIngredients = new ArrayList<>();
    private final List<T> allIngredients = new ArrayList<>();
    private final legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<T> ingredientRenderer;
    private final legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<T> ingredientHelper;
    private legacyconnector.v1_12_2.mezz.jei.api.gui.ITooltipCallback<T> tooltipCallback;
    private legacyconnector.v1_12_2.mezz.jei.api.gui.IDrawable background;
    private boolean enabled;

    /** A slot that is only matched against a container, never drawn. */
    public GuiIngredient(int slotIndex, boolean input, int xPosition, int yPosition, int width, int height) {
        this(slotIndex, input, null, null, new Rectangle(xPosition, yPosition, width, height), 0, 0, 0);
    }

    public GuiIngredient(int slotIndex, boolean input, legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<T> ingredientRenderer,
            legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<T> ingredientHelper, Rectangle rect, int xPadding, int yPadding, int cycleOffset) {
        this.ingredientRenderer = ingredientRenderer;
        this.ingredientHelper = ingredientHelper;
        this.slotIndex = slotIndex;
        this.input = input;
        this.rect = rect;
        this.xPadding = xPadding;
        this.yPadding = yPadding;
        this.cycleTimer = new CycleTimer(cycleOffset);
    }

    /** The slot's own rectangle: a mod moves the slot by changing it. */
    public Rectangle getRect() {
        return rect;
    }

    public boolean isMouseOver(int xOffset, int yOffset, int mouseX, int mouseY) {
        int x = mouseX - xOffset - rect.x, y = mouseY - yOffset - rect.y;
        return enabled && x >= 0 && y >= 0 && x < rect.width && y < rect.height;
    }

    @Override
    public T getDisplayedIngredient() {
        return cycleTimer.getCycledItem(displayIngredients);
    }

    @Override
    public List<T> getAllIngredients() {
        return allIngredients;
    }

    public void set(List<T> ingredients) {
        set(ingredients, null);
    }

    /** Fills the slot. It shows only the ingredient that is looked up when it holds that; else those the list does not hide, or all if it hides all. */
    public void set(List<T> ingredients, IFocus<T> focus) {
        displayIngredients.clear();
        allIngredients.clear();
        List<T> shown = ingredients == null ? List.of() : ingredientHelper == null ? ingredients : ingredientHelper.expandSubtypes(ingredients);
        T match = focus == null || ingredientHelper == null || !isMode(focus.getMode()) ? null : ingredientHelper.getMatch(shown, focus.getValue());
        if (match != null) displayIngredients.add(match);
        else displayIngredients.addAll(withoutHidden(shown));
        if (ingredients != null) allIngredients.addAll(ingredients);
        enabled = !displayIngredients.isEmpty();
    }

    private static <T> List<T> withoutHidden(List<T> ingredients) {
        var registry = legacyconnector.v1_12_2.mezz.jei.Internal.mcc$ingredientRegistry();
        if (ingredients.isEmpty() || registry == null) return ingredients;
        List<T> visible = new ArrayList<>();
        for (T ingredient : ingredients) {
            if (ingredient == null || registry.isIngredientVisible(ingredient, null)) visible.add(ingredient);
            if (visible.size() > MAX_DISPLAYED) return visible;
        }
        return visible.isEmpty() ? ingredients : visible;
    }

    public void setBackground(legacyconnector.v1_12_2.mezz.jei.api.gui.IDrawable background) {
        this.background = background;
    }

    public void setTooltipCallback(legacyconnector.v1_12_2.mezz.jei.api.gui.ITooltipCallback<T> tooltipCallback) {
        this.tooltipCallback = tooltipCallback;
    }

    /** The background at the slot, then the ingredient inside its padding. */
    public void draw(Minecraft minecraft, int xOffset, int yOffset) {
        cycleTimer.onDraw();
        if (background != null) background.draw(minecraft, xOffset + rect.x, yOffset + rect.y);
        if (ingredientRenderer == null) return;
        T value = getDisplayedIngredient();
        try {
            ingredientRenderer.render(minecraft, xOffset + rect.x + xPadding, yOffset + rect.y + yPadding, value);
        } catch (RuntimeException | LinkageError e) {
            if (value != null) throw ErrorUtil.createRenderIngredientException(e, value);
            throw e;
        }
    }

    /** Covers the ingredient with the colour. JEI 4 left the depth test off afterwards. */
    public void drawHighlight(Minecraft minecraft, Color color, int xOffset, int yOffset) {
        int x = rect.x + xOffset + xPadding;
        int y = rect.y + yOffset + yPadding;
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        drawRect(x, y, x + rect.width - 2 * xPadding, y + rect.height - 2 * yPadding, color.getRGB());
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** The lines of the shown ingredient's tooltip, the callback's included; empty when it shows none. */
    @SuppressWarnings("unchecked")
    public List<String> mcc$tooltip(Minecraft minecraft, List<? extends legacyconnector.v1_12_2.mezz.jei.api.gui.ITooltipCallback<T>> callbacks) {
        T value = getDisplayedIngredient();
        if (value == null || ingredientRenderer == null || ingredientHelper == null) return List.of();
        var flag = legacyconnector.v1_12_2.mezz.jei.render.IngredientRenderer.mcc$tooltipFlag(minecraft);
        List<String> tooltip = ingredientRenderer.getTooltip(minecraft, value, flag);
        tooltip = new ArrayList<>(legacyconnector.v1_12_2.mezz.jei.startup.ForgeModIdHelper.getInstance().addModNameToIngredientTooltip(tooltip, value, ingredientHelper));
        if (tooltipCallback != null) tooltipCallback.onTooltip(slotIndex, input, value, tooltip);
        for (var callback : callbacks) callback.onTooltip(slotIndex, input, value, tooltip);
        if (value instanceof legacyconnector.v1_12_2.net.minecraft.item.ItemStack) {
            String ore = legacyconnector.v1_12_2.mezz.jei.Internal.getStackHelper().getOreDictEquivalent((List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack>) allIngredients);
            if (ore != null) {
                tooltip.add(legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.GRAY
                        + legacyconnector.v1_12_2.mezz.jei.util.Translator.translateToLocalFormatted("jei.tooltip.recipe.ore.dict", ore));
            }
        }
        return tooltip;
    }

    @Override
    public boolean isInput() {
        return input;
    }

    public boolean isMode(IFocus.Mode mode) {
        return mode == (input ? IFocus.Mode.INPUT : IFocus.Mode.OUTPUT);
    }

    public int getSlotIndex() {
        return slotIndex;
    }

    public int getX() {
        return rect.x;
    }

    public int getY() {
        return rect.y;
    }

    public int getWidth() {
        return rect.width;
    }

    public int getHeight() {
        return rect.height;
    }
}
