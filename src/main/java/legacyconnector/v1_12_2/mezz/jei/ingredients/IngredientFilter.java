package legacyconnector.v1_12_2.mezz.jei.ingredients;

import com.google.common.collect.ImmutableList;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import legacyconnector.v1_12_2.mezz.jei.config.Config;
import legacyconnector.v1_12_2.mezz.jei.gui.ingredients.IIngredientListElement;
import legacyconnector.v1_12_2.mezz.jei.suffixtree.CombinedSearchTrees;
import legacyconnector.v1_12_2.mezz.jei.suffixtree.GeneralizedSuffixTree;
import legacyconnector.v1_12_2.mezz.jei.suffixtree.ISearchTree;
import legacyconnector.v1_12_2.mezz.jei.util.Translator;

/**
 * JEI 4's (1.12.2) filtered ingredient list. The modern JEI searches; its result is answered here. A mod that puts its own search into
 * {@link #combinedSearchTrees} gets JEI 4's search over its trees from this class instead (the list on the screen stays the modern one).
 */
@SuppressWarnings("rawtypes")
public class IngredientFilter implements legacyconnector.v1_12_2.mezz.jei.api.IIngredientFilter {
    private static final Pattern QUOTE_PATTERN = Pattern.compile("\"");
    private static final Pattern FILTER_SPLIT_PATTERN = Pattern.compile("(-?\".*?(?:\"|$)|\\S+)");

    /** Every ingredient, in the list's order; plugins read it by reflection. The search trees answer with places in it. */
    private final List<IIngredientListElement> elementList = new Elements();
    private final ISearchTree searchTree = new Texts(e -> List.of(Translator.toLowercaseWithLocale(e.getDisplayName())));
    private final List<Prefixed> prefixedSearchTrees = List.of(
            new Prefixed('@', Config.getModNameSearchMode(), new Texts(IIngredientListElement::getModNameStrings)),
            new Prefixed('#', Config.getTooltipSearchMode(), new Texts(IIngredientListElement::getTooltipStrings)),
            new Prefixed('$', Config.getOreDictSearchMode(), new Texts(IIngredientListElement::getOreDictStrings)),
            new Prefixed('%', Config.getCreativeTabSearchMode(), new Texts(IIngredientListElement::getCreativeTabsStrings)),
            new Prefixed('^', Config.getColorSearchMode(), new Texts(IIngredientListElement::getColorStrings)),
            new Prefixed('&', Config.getResourceIdSearchMode(), new Texts(e -> List.of(e.getResourceId()))));
    /** Search mods replace this one by reflection. */
    private CombinedSearchTrees combinedSearchTrees = new CombinedSearchTrees();
    private final CombinedSearchTrees ownSearchTrees = combinedSearchTrees;
    private String filterCached;
    private List<IIngredientListElement> ingredientListCached = Collections.emptyList();

    private record Prefixed(char prefix, Config.SearchMode mode, ISearchTree tree) {}

    public IngredientFilter() {
        combinedSearchTrees.addSearchTree(searchTree);
        for (var p : prefixedSearchTrees) if (p.mode() == Config.SearchMode.ENABLED) combinedSearchTrees.addSearchTree(p.tree());
    }

    /** The entries, made the first time somebody reads them: most games never do. */
    private static final class Elements extends AbstractList<IIngredientListElement> {
        private List<IIngredientListElement> made;

        @SuppressWarnings("unchecked")
        private synchronized List<IIngredientListElement> made() {
            if (made != null) return made;
            List<IIngredientListElement> list = new ArrayList<>();
            var registry = legacyconnector.v1_12_2.mezz.jei.Internal.getIngredientRegistry();
            var names = legacyconnector.v1_12_2.mezz.jei.startup.ForgeModIdHelper.getInstance();
            int order = 0;
            for (var type : registry.getRegisteredIngredientTypes()) {
                var helper = registry.getIngredientHelper(type);
                var renderer = registry.getIngredientRenderer(type);
                for (Object ingredient : registry.getAllIngredients(type)) {
                    var element = IngredientListElement.create(ingredient, (legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper) helper,
                            (legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer) renderer, names, order++);
                    if (element != null) list.add(element);
                }
            }
            list.sort(IngredientListElementComparator.INSTANCE);
            for (var element : list) element.setVisible(registry.isIngredientVisible(element.getIngredient(), null));
            made = list;
            return list;
        }

        @Override
        public IIngredientListElement get(int index) {
            return made().get(index);
        }

        @Override
        public int size() {
            return made().size();
        }
    }

    /** One text index over the entries, built on its first search. */
    private final class Texts implements ISearchTree {
        private final Function<IIngredientListElement, Collection<String>> strings;
        private GeneralizedSuffixTree tree;

        Texts(Function<IIngredientListElement, Collection<String>> strings) {
            this.strings = strings;
        }

        @Override
        public synchronized IntSet search(String word) {
            if (tree == null) {
                var made = new GeneralizedSuffixTree();
                for (int i = 0; i < elementList.size(); i++) {
                    try {
                        for (String s : strings.apply(elementList.get(i))) made.put(s, i);
                    } catch (RuntimeException | LinkageError e) {
                        // an ingredient whose tooltip fails is not found by it
                    }
                }
                tree = made;
            }
            return tree.search(word);
        }
    }

    public void invalidateCache() {
        filterCached = null;
    }

    /** The entries JEI 4's search finds for the current text, sorted as the list. */
    public List<IIngredientListElement> getIngredientList() {
        String text = Translator.toLowercaseWithLocale(Config.getFilterText());
        if (!text.equals(filterCached)) {
            ingredientListCached = Collections.unmodifiableList(mcc$search(text));
            filterCached = text;
        }
        return ingredientListCached;
    }

    @Override
    public ImmutableList<Object> getFilteredIngredients() {
        if (combinedSearchTrees == ownSearchTrees) return org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay.filtered();
        var out = ImmutableList.builder();
        for (var element : getIngredientList()) out.add(element.getIngredient());
        return out.build();
    }

    public int size() {
        return getFilteredIngredients().size();
    }

    @Override
    public String getFilterText() {
        return Config.getFilterText();
    }

    @Override
    public void setFilterText(String filterText) {
        legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil.checkNotNull(filterText, "filterText");
        Config.setFilterText(filterText);
    }

    /** JEI 4's search text: alternatives between bars; in one, every word must be found, one after a minus must not, quotes keep words together. */
    List<IIngredientListElement> mcc$search(String text) {
        IntSet matches = null;
        for (String filter : text.split("\\|")) {
            IntSet found = elements(filter);
            if (found == null) continue;
            if (matches == null) matches = found;
            else matches.addAll(found);
        }
        List<IIngredientListElement> out = new ArrayList<>();
        if (matches == null) {
            for (var element : elementList) if (element.isVisible()) out.add(element);
            return out;
        }
        int[] places = matches.toIntArray();
        Arrays.sort(places);
        for (int place : places) if (elementList.get(place).isVisible()) out.add(elementList.get(place));
        return out;
    }

    /** What one alternative finds; null when it searches for nothing. */
    private IntSet elements(String filter) {
        Matcher words = FILTER_SPLIT_PATTERN.matcher(filter);
        IntSet matches = null;
        IntSet without = null;
        while (words.find()) {
            String word = words.group(1);
            boolean remove = word.startsWith("-");
            IntSet found = results(QUOTE_PATTERN.matcher(remove ? word.substring(1) : word).replaceAll(""));
            if (found == null) continue;
            if (remove) {
                if (without == null) without = found;
                else without.addAll(found);
                continue;
            }
            if (matches == null) matches = found;
            else matches.retainAll(found);
            if (matches.isEmpty()) break;
        }
        if (matches != null && without != null) matches.removeAll(without);
        return matches;
    }

    private IntSet results(String word) {
        if (word.isEmpty()) return null;
        for (var p : prefixedSearchTrees) {
            if (p.prefix() != word.charAt(0) || p.mode() == Config.SearchMode.DISABLED) continue;
            return word.length() == 1 ? null : p.tree().search(word.substring(1));
        }
        return combinedSearchTrees.search(word);
    }
}
