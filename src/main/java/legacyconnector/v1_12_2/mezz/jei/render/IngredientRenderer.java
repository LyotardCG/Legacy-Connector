package legacyconnector.v1_12_2.mezz.jei.render;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.mezz.jei.gui.ingredients.IIngredientListElement;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;

/** JEI 4's (1.12.2) drawing of one list entry: the ingredient, its highlight and its tooltip. Mods use it to show an ingredient of their own screen the way JEI does. */
public class IngredientRenderer<T> {
    private static final Rectangle DEFAULT_AREA = new Rectangle(0, 0, 16, 16);
    protected final IIngredientListElement<T> element;
    protected Rectangle area = DEFAULT_AREA;
    protected int padding;

    public IngredientRenderer(IIngredientListElement<T> element) {
        this.element = element;
    }

    public void setArea(Rectangle area) {
        this.area = area;
    }

    public void setPadding(int padding) {
        this.padding = padding;
    }

    public IIngredientListElement<T> getElement() {
        return element;
    }

    public Rectangle getArea() {
        return area;
    }

    /** Draws the ingredient inside the padding. JEI 4 also marked ingredients the player had hidden, in edit mode; the modern JEI marks them in its own list. */
    public void renderSlow() {
        try {
            element.getIngredientRenderer().render(Minecraft.getMinecraft(), area.x + padding, area.y + padding, element.getIngredient());
        } catch (RuntimeException | LinkageError e) {
            throw legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil.createRenderIngredientException(e, element.getIngredient());
        }
    }

    public void drawHighlight() {
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.colorMask(true, true, true, false);
        legacyconnector.v1_12_2.net.minecraftforge.fml.client.config.GuiUtils.drawGradientRect(0, area.x, area.y, area.x + area.width, area.y + area.height, 0x80FFFFFF, 0x80FFFFFF);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.enableDepth();
    }

    public void drawTooltip(Minecraft minecraft, int mouseX, int mouseY) {
        T ingredient = element.getIngredient();
        var tooltip = legacyconnector.v1_12_2.mezz.jei.startup.ForgeModIdHelper.getInstance().addModNameToIngredientTooltip(tooltipOf(minecraft, element), ingredient, element.getIngredientHelper());
        var font = element.getIngredientRenderer().getFontRenderer(minecraft, ingredient);
        var stack = element.getIngredientHelper().getCheatItemStack(ingredient);
        legacyconnector.v1_12_2.mezz.jei.gui.TooltipRenderer.drawHoveringText(stack, minecraft, tooltip, mouseX, mouseY, font);
    }

    /** The renderer's lines, or the crash notice when it fails. */
    private static <V> List<String> tooltipOf(Minecraft minecraft, IIngredientListElement<V> element) {
        try {
            return element.getIngredientRenderer().getTooltip(minecraft, element.getIngredient(), mcc$tooltipFlag(minecraft));
        } catch (RuntimeException | LinkageError e) {
            legacyconnector.v1_12_2.mezz.jei.util.Log.get().error("Tooltip crashed.", e);
            List<String> tooltip = new ArrayList<>();
            tooltip.add(legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.RED + legacyconnector.v1_12_2.mezz.jei.util.Translator.translateToLocal("jei.tooltip.error.crash"));
            return tooltip;
        }
    }

    /** Advanced tooltips as the player has them switched (F3+H). */
    public static legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag mcc$tooltipFlag(Minecraft minecraft) {
        var settings = Minecraft.mcc$get$gameSettings(minecraft);
        return settings != null && legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings.mcc$get$advancedItemTooltips(settings)
                ? legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag.TooltipFlags.ADVANCED : legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL;
    }
}
