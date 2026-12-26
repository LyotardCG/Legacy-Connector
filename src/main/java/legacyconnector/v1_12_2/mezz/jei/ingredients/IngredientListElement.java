package legacyconnector.v1_12_2.mezz.jei.ingredients;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer;
import legacyconnector.v1_12_2.mezz.jei.startup.IModIdHelper;
import legacyconnector.v1_12_2.mezz.jei.util.Log;
import legacyconnector.v1_12_2.mezz.jei.util.Translator;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;

/** JEI 4's (1.12.2) list entry of an ingredient, its names read once from the ingredient's helper. */
public class IngredientListElement<V> implements legacyconnector.v1_12_2.mezz.jei.gui.ingredients.IIngredientListElement<V> {
    private final V ingredient;
    private final int orderIndex;
    private final IIngredientHelper<V> ingredientHelper;
    private final IIngredientRenderer<V> ingredientRenderer;
    private final String displayName;
    /** The mod shown for the ingredient first, then the mod that registered it when that is another one. */
    private final List<String> modIds = new ArrayList<>();
    private final List<String> modNames = new ArrayList<>();
    private final String resourceId;
    private boolean visible = true;

    /** The entry, or null (with a warning) for an ingredient whose helper fails. */
    public static <V> IngredientListElement<V> create(V ingredient, IIngredientHelper<V> ingredientHelper, IIngredientRenderer<V> ingredientRenderer,
            IModIdHelper modIdHelper, int orderIndex) {
        try {
            return new IngredientListElement<>(ingredient, orderIndex, ingredientHelper, ingredientRenderer, modIdHelper);
        } catch (RuntimeException e) {
            try {
                Log.get().warn("Found a broken ingredient {}", ingredientHelper.getErrorInfo(ingredient), e);
            } catch (RuntimeException e2) {
                Log.get().warn("Found a broken ingredient.", e2);
            }
            return null;
        }
    }

    protected IngredientListElement(V ingredient, int orderIndex, IIngredientHelper<V> ingredientHelper, IIngredientRenderer<V> ingredientRenderer,
            IModIdHelper modIdHelper) {
        this.ingredient = ingredient;
        this.orderIndex = orderIndex;
        this.ingredientHelper = ingredientHelper;
        this.ingredientRenderer = ingredientRenderer;
        String shownMod = ingredientHelper.getDisplayModId(ingredient);
        String mod = ingredientHelper.getModId(ingredient);
        modIds.add(shownMod);
        if (!mod.equals(shownMod)) modIds.add(mod);
        for (String id : modIds) modNames.add(modIdHelper.getModNameForModId(id));
        this.displayName = plain(ingredientHelper.getDisplayName(ingredient));
        this.resourceId = ingredientHelper.getResourceId(ingredient);
    }

    private static String plain(String text) {
        String plain = TextFormatting.getTextWithoutFormattingCodes(text);
        return plain == null ? "" : plain;
    }

    private static String withoutSpaces(String text) {
        return text.replaceAll("\\s", "");
    }

    @Override
    public final V getIngredient() {
        return ingredient;
    }

    @Override
    public int getOrderIndex() {
        return orderIndex;
    }

    @Override
    public IIngredientHelper<V> getIngredientHelper() {
        return ingredientHelper;
    }

    @Override
    public IIngredientRenderer<V> getIngredientRenderer() {
        return ingredientRenderer;
    }

    @Override
    public final String getDisplayName() {
        return displayName;
    }

    @Override
    public String getModNameForSorting() {
        return modNames.get(0);
    }

    /** Each mod's id, its id without spaces and its lower-case name without spaces. */
    @Override
    public Set<String> getModNameStrings() {
        Set<String> out = new HashSet<>();
        for (int i = 0; i < modIds.size(); i++) {
            out.add(modIds.get(i));
            out.add(withoutSpaces(modIds.get(i)));
            out.add(withoutSpaces(modNames.get(i).toLowerCase(Locale.ENGLISH)));
        }
        return out;
    }

    /** The tooltip in lower case without the mod's id and name, the ingredient's name and its id; lines left empty by that are dropped. */
    @Override
    public final List<String> getTooltipStrings() {
        Set<String> known = new LinkedHashSet<>(List.of(modIds.get(0), modNames.get(0).toLowerCase(Locale.ENGLISH), Translator.toLowercaseWithLocale(displayName), resourceId));
        List<String> out = new ArrayList<>();
        for (String line : ingredientRenderer.getTooltip(legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft(), ingredient,
                legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL)) {
            String text = Translator.toLowercaseWithLocale(plain(line));
            for (String word : known) text = text.replace(word, "");
            if (!text.isEmpty()) out.add(text);
        }
        return out;
    }

    @Override
    public Collection<String> getOreDictStrings() {
        return ingredientHelper.getOreDictNames(ingredient).stream().map(s -> s.toLowerCase(Locale.ENGLISH)).toList();
    }

    @Override
    public Collection<String> getCreativeTabsStrings() {
        return ingredientHelper.getCreativeTabNames(ingredient).stream().map(Translator::toLowercaseWithLocale).toList();
    }

    /** JEI 4 named the colours of the ingredient's texture here, for a search that was off by default; the layer does not compute them. */
    @Override
    public Collection<String> getColorStrings() {
        return List.of();
    }

    @Override
    public String getResourceId() {
        return resourceId;
    }

    @Override
    public boolean isVisible() {
        return visible;
    }

    @Override
    public void setVisible(boolean visible) {
        this.visible = visible;
    }
}
