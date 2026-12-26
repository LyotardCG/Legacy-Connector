package org.kylebeep.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_12_2.mezz.jei.api.search.ISearchIndex;
import legacyconnector.v1_12_2.mezz.jei.suffixtree.CombinedSearchTrees;
import legacyconnector.v1_12_2.mezz.jei.suffixtree.GeneralizedSuffixTree;
import org.junit.jupiter.api.Test;

/** JEI 4's search trees and a plugin's own search index, without a game. */
class Jei1122SearchTest {
    @Test
    void aTreeFindsEveryPartOfItsTexts() {
        var tree = new GeneralizedSuffixTree();
        assertEquals(-1, tree.getHighestIndex());
        tree.put("iron ingot", 0);
        tree.put("gold ingot", 1);
        tree.put("iron ore", 1);
        assertEquals(Set.of(0, 1), tree.search("ingot"));
        assertEquals(Set.of(0, 1), tree.search("iron"));
        assertEquals(Set.of(1), tree.search("ld in"));
        assertTrue(tree.search("tin").isEmpty());
        assertTrue(tree.search("").isEmpty());
        tree.search("ingot").clear(); // the caller's own set
        assertEquals(Set.of(0, 1), tree.search("ingot"));
        assertEquals("The input index must not be less than any of the previously inserted ones. Got 0, expected at least 1",
                assertThrows(IllegalStateException.class, () -> tree.put("late", 0)).getMessage());
    }

    @Test
    void combinedTreesFindWhatAnyOfThemFinds() {
        var names = new GeneralizedSuffixTree();
        names.put("stone", 0);
        var tooltips = new GeneralizedSuffixTree();
        tooltips.put("stonecutting", 4);
        var both = new CombinedSearchTrees();
        assertTrue(both.search("stone").isEmpty());
        both.addSearchTree(names);
        both.addSearchTree(tooltips);
        assertEquals(Set.of(0, 4), both.search("stone"));
    }

    /** What a mod's index looks like: it finds texts by their first letters. */
    static final class Prefixes<T> implements ISearchIndex<T> {
        final Map<String, T> entries = new HashMap<>();

        @Override
        public void getSearchResults(String token, Set<T> results) {
            entries.forEach((k, v) -> {
                if (k.startsWith(token)) results.add(v);
            });
        }

        @Override
        public void getAllElements(Set<T> results) {
            results.addAll(entries.values());
        }

        @Override
        public void put(String key, T value) {
            entries.put(key, value);
        }

        @Override
        public String statistics() {
            return "prefixes: " + entries.size();
        }
    }

    @Test
    void aPluginsIndexIsTheModernStorage() {
        var storage = new Jei1122Search.Storage<>(new Prefixes<String>());
        storage.put("tie", "iron");
        storage.put("jin", "gold");
        List<String> found = new ArrayList<>();
        storage.getSearchResults("ti", found::addAll);
        assertEquals(List.of("iron"), found);
        storage.getAllElements(found::addAll);
        assertEquals(3, found.size());
        assertEquals("prefixes: 2", storage.statistics());
    }

    @Test
    void theAreaOfAnIngredientIsFoundAroundTheMouse() throws Exception {
        var slot = new Rectangle(40, 20, 18, 16);
        assertEquals(slot, Jei1122Overlay.area(slot::contains, 45, 33));
        assertEquals(slot, Jei1122Overlay.area(slot::contains, 40, 20));
        assertNull(Jei1122Overlay.area(slot::contains, 39, 20));
    }
}
