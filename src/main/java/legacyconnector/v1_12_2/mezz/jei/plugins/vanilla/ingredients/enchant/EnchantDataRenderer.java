package legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.enchant;

import java.util.List;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentData;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** JEI 4's (1.12.2) renderer for enchantments: their enchanted book. */
public class EnchantDataRenderer implements IIngredientRenderer<EnchantmentData> {
    private final IIngredientRenderer<ItemStack> itemRenderer;
    private final EnchantedBookCache cache;

    public EnchantDataRenderer(IIngredientRenderer<ItemStack> itemRenderer, EnchantedBookCache cache) {
        this.itemRenderer = itemRenderer;
        this.cache = cache;
    }

    @Override
    public void render(Minecraft minecraft, int xPosition, int yPosition, EnchantmentData ingredient) {
        if (ingredient != null) itemRenderer.render(minecraft, xPosition, yPosition, cache.getEnchantedBook(ingredient));
    }

    @Override
    public List<String> getTooltip(Minecraft minecraft, EnchantmentData ingredient, legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag tooltipFlag) {
        return itemRenderer.getTooltip(minecraft, cache.getEnchantedBook(ingredient), tooltipFlag);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.client.gui.FontRenderer getFontRenderer(Minecraft minecraft, EnchantmentData ingredient) {
        return itemRenderer.getFontRenderer(minecraft, cache.getEnchantedBook(ingredient));
    }
}
