package legacyconnector.v1_12_2.net.minecraft.client.util;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * The creative search's index: objects found by any substring of their texts. All texts lie one after the other in {@link #chars}, each ended by -1; an
 * entry of the index is a place in them, kept as its object ({@link #suffixToT}) and the distance from the start of that object's text
 * ({@link #offsets}). {@link #generate} sorts the entries by the text that follows, so a search is two binary searches.
 */
public class SuffixArray<T> {
    private static final boolean DEBUG_PRINT_COMPARISONS = Boolean.parseBoolean(System.getProperty("SuffixArray.printComparisons", "false"));
    private static final boolean DEBUG_PRINT_ARRAY = Boolean.parseBoolean(System.getProperty("SuffixArray.printArray", "false"));
    private static final org.apache.logging.log4j.Logger LOGGER = org.apache.logging.log4j.LogManager.getLogger();
    private static final int END = -1;

    protected final List<T> list = new ArrayList<>();
    private final IntList chars = new IntArrayList();
    private final IntList wordStarts = new IntArrayList();
    private IntList suffixToT = new IntArrayList();
    private IntList offsets = new IntArrayList();
    private int maxStringLength;
    /** Members of an earlier version of this class, not of 1.12.2's. */
    @Deprecated
    private final List<T> objects = list;
    @Deprecated
    private final List<String> texts = new ArrayList<>();

    public SuffixArray() {
    }

    public void add(T object, String text) {
        int word = list.size();
        list.add(object);
        texts.add(text);
        wordStarts.add(chars.size());
        maxStringLength = Math.max(maxStringLength, text.length());
        for (int i = 0; i <= text.length(); i++) {
            suffixToT.add(word);
            offsets.add(i);
            chars.add(i < text.length() ? text.charAt(i) : END);
        }
    }

    /**
     * Sorts the index: by one character, then by twice as many each round. 1.12.2 stopped a round early (texts that agree in more than half of the longest
     * one's length stayed unsorted, and with no text over two characters the index was unusable); this goes on to the longest text's length.
     */
    public void generate() {
        int size = chars.size();
        int[] rank = chars.toIntArray();
        int[] order = new int[size];
        for (int i = 0; i < size; i++) order[i] = i;
        long[] key = new long[size];
        for (int known = 1; known == 1 || known < maxStringLength + 1; known *= 2) {
            for (int i = 0; i < size; i++) {
                int next = i + known < size ? rank[i + known] : -2;
                key[i] = (long) rank[i] << 32 | (next ^ Integer.MIN_VALUE) & 0xFFFFFFFFL;
            }
            IntArrays.quickSort(order, (a, b) -> {
                int c = Long.compare(key[a], key[b]);
                return c != 0 ? c : Integer.compare(a, b);
            });
            for (int i = 0; i < size; i++) rank[order[i]] = i > 0 && key[order[i]] == key[order[i - 1]] ? rank[order[i - 1]] : i;
        }
        IntList words = new IntArrayList(size);
        IntList places = new IntArrayList(size);
        for (int at : order) {
            words.add(suffixToT.getInt(at));
            places.add(offsets.getInt(at));
        }
        suffixToT = words;
        offsets = places;
        if (DEBUG_PRINT_ARRAY) {
            for (int i = 0; i < size; i++) LOGGER.debug("{} {}", i, getString(i));
        }
    }

    /** An entry's text with a mark at its place, for the debug output. */
    private String getString(int entry) {
        int start = wordStarts.getInt(suffixToT.getInt(entry));
        StringBuilder out = new StringBuilder();
        for (int i = start; i < chars.size(); i++) {
            if (i - start == offsets.getInt(entry)) out.append('^');
            if (chars.getInt(i) == END) break;
            out.append((char) chars.getInt(i));
        }
        return out.toString();
    }

    /** Where the query lies relative to an entry; 0 when the entry's text goes on with it. */
    private int compare(String query, int entry) {
        int at = wordStarts.getInt(suffixToT.getInt(entry)) + offsets.getInt(entry);
        int result = 0;
        for (int i = 0; i < query.length() && result == 0; i++) {
            int c = chars.getInt(at + i);
            if (c == END) result = 1;
            else result = Integer.signum(query.charAt(i) - c);
            if (c == END) break;
        }
        if (DEBUG_PRINT_COMPARISONS) LOGGER.debug("comparing \"{}\" with {} \"{}\": {}", query, entry, getString(entry), result);
        return result;
    }

    /** The first entry behind those before the query; {@code after} counts the ones that match as before it too. */
    private int bound(String query, boolean after) {
        int low = 0;
        int high = suffixToT.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            int c = compare(query, middle);
            if (c > 0 || after && c == 0) low = middle + 1;
            else high = middle;
        }
        return low;
    }

    /** The objects with a text containing the query, in the order they were added. */
    public List<T> search(String query) {
        Set<Integer> words = new TreeSet<>();
        for (int i = bound(query, false), end = bound(query, true); i < end; i++) words.add(suffixToT.getInt(i));
        Set<T> found = new LinkedHashSet<>();
        for (int word : words) found.add(list.get(word));
        return new ArrayList<>(found);
    }
}
