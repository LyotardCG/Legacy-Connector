package legacyconnector.v1_12_2.mezz.jei.suffixtree;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JEI 4's (1.12.2) index of texts by every part of them. The answers are JEI's; it is kept as the plain texts and looked through on a search
 * (some ten thousand names), since the modern JEI has the index that is searched on every key press.
 */
public class GeneralizedSuffixTree implements ISearchTree {
    private final Map<String, IntSet> entries = new LinkedHashMap<>();
    private int highestIndex = -1;

    /** The numbers of the texts that contain the word, as a set of the caller's own; none for an empty word. */
    @Override
    public IntSet search(String word) {
        IntSet found = new IntOpenHashSet();
        if (word.isEmpty()) return found;
        for (var e : entries.entrySet()) if (e.getKey().contains(word)) found.addAll(e.getValue());
        return found;
    }

    /** Adds a text under a number; numbers may repeat but never go down. */
    public void put(String key, int index) {
        if (index < highestIndex) {
            throw new IllegalStateException("The input index must not be less than any of the previously inserted ones. Got " + index
                    + ", expected at least " + highestIndex);
        }
        highestIndex = index;
        if (!key.isEmpty()) entries.computeIfAbsent(key, k -> new IntOpenHashSet(1)).add(index);
    }

    public int getHighestIndex() {
        return highestIndex;
    }

    /** Only freed memory. */
    public void trimToSize() {
    }
}
