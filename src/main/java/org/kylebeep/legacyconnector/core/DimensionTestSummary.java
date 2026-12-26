package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The result line of the dimension self tests (1.7.10 and 1.12.2 lanes). A dimension of only air counts as generated nowhere: it is named, and
 * told apart by whether its mod's chunk generator ran and made no block (a void world on purpose looks like this; the mod's other code may still
 * have failed, which the log says) or something went wrong on the way there.
 */
public final class DimensionTestSummary {
    private int total;
    private int generated;
    private final List<String> madeVoid = new ArrayList<>();
    private final List<String> empty = new ArrayList<>();
    private final List<String> placeholders = new ArrayList<>();

    /** {@code blocks}: the blocks found in the area; {@code problem}: why the generator could not do its work, or null if it did. */
    public void tested(Object dimension, int blocks, String problem) {
        total++;
        if (blocks > 0) generated++;
        else if (problem == null) madeVoid.add(String.valueOf(dimension));
        else empty.add(dimension + " (" + problem + ")");
    }

    /** A level that is no dimension of the mod (a provider type without a registered dimension): not tested. */
    public void placeholder(Object dimension) {
        placeholders.add(String.valueOf(dimension));
    }

    public boolean nothing() {
        return total == 0 && placeholders.isEmpty();
    }

    /** {@code 2 of 4 mod dimensions generated, 1 void by its generator [..], 1 EMPTY [.. (why)]}; the empty kinds only when there are any. */
    public String line() {
        StringBuilder sb = new StringBuilder().append(generated).append(" of ").append(total).append(" mod dimensions generated");
        if (!madeVoid.isEmpty()) sb.append(", ").append(madeVoid.size()).append(" void by the mod's own generator ").append(madeVoid);
        if (!empty.isEmpty()) sb.append(", ").append(empty.size()).append(" EMPTY ").append(empty);
        if (!placeholders.isEmpty()) sb.append("; not tested, a provider type without a dimension: ").append(placeholders);
        return sb.toString();
    }
}
