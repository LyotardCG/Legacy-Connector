package legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.item;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus;
import legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary;

/** JEI 4's (1.12.2) helper for items. */
public class ItemStackHelper implements legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<ItemStack> {
    private final legacyconnector.v1_12_2.mezz.jei.startup.StackHelper stackHelper;

    public ItemStackHelper(legacyconnector.v1_12_2.mezz.jei.startup.StackHelper stackHelper) {
        this.stackHelper = stackHelper;
    }

    private legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation name(ItemStack ingredient) {
        ErrorUtil.checkNotEmpty(ingredient);
        var name = ingredient.getItem().getRegistryName();
        if (name == null) throw new IllegalStateException("item.getRegistryName() returned null for: " + getErrorInfo(ingredient));
        return name;
    }

    @Override
    public List<ItemStack> expandSubtypes(List<ItemStack> contained) {
        return stackHelper.getAllSubtypes(contained);
    }

    /** Looking up a fluid's block looks up the fluid. */
    @Override
    public IFocus<?> translateFocus(IFocus<ItemStack> focus, IFocusFactory focusFactory) {
        if (focus.getValue().getItem() instanceof legacyconnector.v1_12_2.net.minecraft.item.ItemBlock item) {
            var fluid = FluidRegistry.lookupFluidForBlock(item.getBlock());
            if (fluid != null) return focusFactory.createFocus(focus.getMode(), new legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack(fluid, 1000));
        }
        return focus;
    }

    @Override
    public ItemStack getMatch(Iterable<ItemStack> ingredients, ItemStack toMatch) {
        return stackHelper.containsStack(ingredients, toMatch);
    }

    @Override
    public String getDisplayName(ItemStack ingredient) {
        return ErrorUtil.checkNotNull(ingredient.getDisplayName(), "itemStack.getDisplayName()");
    }

    @Override
    public String getUniqueId(ItemStack ingredient) {
        ErrorUtil.checkNotEmpty(ingredient);
        return stackHelper.getUniqueIdentifierForStack(ingredient);
    }

    /** One id for all subtypes of the item. */
    @Override
    public String getWildcardId(ItemStack ingredient) {
        return name(ingredient).toString();
    }

    @Override
    public String getModId(ItemStack ingredient) {
        return name(ingredient).getResourceDomain();
    }

    /** The mod the item says it comes from (an enchanted book: the enchantment's). */
    @Override
    public String getDisplayModId(ItemStack ingredient) {
        ErrorUtil.checkNotEmpty(ingredient);
        String modId = ingredient.getItem().getCreatorModId(ingredient);
        if (modId == null) throw new IllegalStateException("item.getCreatorModId() returned null for: " + getErrorInfo(ingredient));
        return modId;
    }

    @Override
    public String getResourceId(ItemStack ingredient) {
        return name(ingredient).getResourcePath();
    }

    @Override
    public ItemStack getCheatItemStack(ItemStack ingredient) {
        return ingredient;
    }

    @Override
    public ItemStack copyIngredient(ItemStack ingredient) {
        return ingredient.copy();
    }

    @Override
    public boolean isValidIngredient(ItemStack ingredient) {
        return !ingredient.isEmpty();
    }

    @Override
    public boolean isIngredientOnServer(ItemStack ingredient) {
        return legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.containsValue(ingredient.getItem());
    }

    @Override
    public Collection<String> getOreDictNames(ItemStack ingredient) {
        List<String> names = new ArrayList<>();
        for (int id : OreDictionary.getOreIDs(ingredient)) names.add(OreDictionary.getOreName(id).toLowerCase(Locale.ENGLISH));
        return names;
    }

    @Override
    public Collection<String> getCreativeTabNames(ItemStack ingredient) {
        List<String> names = new ArrayList<>();
        for (var tab : ingredient.getItem().getCreativeTabs()) {
            if (tab != null) names.add(legacyconnector.v1_12_2.net.minecraft.client.resources.I18n.format(tab.getTranslationKey()));
        }
        return names;
    }

    @Override
    public String getErrorInfo(ItemStack ingredient) {
        return ErrorUtil.getItemStackInfo(ingredient);
    }
}
