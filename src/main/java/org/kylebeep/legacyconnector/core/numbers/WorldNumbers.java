package org.kylebeep.legacyconnector.core.numbers;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * The numbers one world gives the blocks or the items of an old version: a finished table, never changed. Old mods save bare numbers, so a name keeps its
 * number as long as the world exists, and the number of a name that is gone for now is given to nobody else (Forge 1.7.10 kept the same list in the world).
 *
 * <p>Two kinds of things have a number: an old mod's own block or item, known by the number it got when the game started ({@link #own}), and the
 * modern game's and modern mods', known by their place in the modern registry ({@link #modern}).
 */
public final class WorldNumbers {
    /** Above every number a short can hold; blocks without an item, which nothing saves as a short, may have theirs from here on. */
    public static final int BEYOND = 1_000_000;
    /** 65535 is the short -1, which means "no stack" in a packet: never given out. */
    static final int END = 65535;

    /** Where a new number is looked for. */
    public enum Place {
        /** Among the block numbers of the old game, else as PLAIN. */
        LOW,
        /** From 4096 on. */
        PLAIN,
        /** From {@link #BEYOND} on. */
        BEYOND,
        /** Anywhere in {@code [lowFirst, limit)}, searched from the end; none when all are taken. Never one that is {@code blocked}. */
        DOWN
    }

    /**
     * One thing that wants a number.
     *
     * @param handle an old mod's own: its number at the start; modern: its place in the modern registry
     * @param before the number it has while no world is open, which worlds from before this table were saved with
     */
    public record Entry(String name, boolean modern, int handle, int before, Place place) {}

    /** What a world was saved with. {@code also}: a second number some things are still found by. */
    public record Saved(Map<String, Integer> numbers, Map<String, Integer> also) {
        public static final Saved NONE = new Saved(Map.of(), Map.of());
    }

    /**
     * The numbers of a version: the low ones are {@code [lowFirst, lowEnd)}, {@code [lowEnd, limit)} the old game's others, used up first; what does not
     * fit goes above. {@code never} names low numbers that are the old game's own.
     */
    public record Space(int lowFirst, int lowEnd, int limit, IntPredicate never) {}

    private final int[] own;
    private final int[] modern;
    /** By number: 0 nobody, n + 1 the old mods' own of start number n, -(place + 1) a modern one. */
    private final int[] at = new int[END];
    private final Map<Integer, Integer> beyond = new HashMap<>();
    private final Saved saved;
    private final Map<String, int[]> moved = new LinkedHashMap<>();
    private final List<String> refused = new ArrayList<>();
    private int over;

    private WorldNumbers(int own, int modern, Saved saved) {
        this.own = new int[own];
        this.modern = new int[modern];
        java.util.Arrays.fill(this.own, -1);
        java.util.Arrays.fill(this.modern, -1);
        this.saved = saved;
    }

    /**
     * @param older the world is from before this table: everything keeps the number it had then, where that number is one
     * @param blocked low numbers another table uses
     */
    public static WorldNumbers build(Space space, List<Entry> entries, Saved saved, boolean older, IntPredicate blocked) {
        return build(space, entries, saved, older, blocked, Set.of());
    }

    /** A list that is only kept in the world; who asks for a number asks the lane. */
    public static WorldNumbers listed(Map<String, Integer> numbers) {
        return new WorldNumbers(0, 0, new Saved(Collections.unmodifiableMap(new LinkedHashMap<>(numbers)), Map.of()));
    }

    /** @param given numbers a {@link #listed} table of the world has given out */
    public static WorldNumbers build(Space space, List<Entry> entries, Saved saved, boolean older, IntPredicate blocked, Set<Integer> given) {
        int own = 0, modern = 0;
        Map<String, Entry> byName = new LinkedHashMap<>();
        for (Entry e : entries) {
            String name = e.name;
            for (int n = 2; byName.containsKey(name); n++) name = e.name + "#" + n;
            byName.put(name, e);
            if (e.modern) modern = Math.max(modern, e.handle + 1);
            else own = Math.max(own, e.handle + 1);
        }
        Map<String, Integer> numbers = new LinkedHashMap<>(), also = new LinkedHashMap<>();
        WorldNumbers w = new WorldNumbers(own, modern, new Saved(Collections.unmodifiableMap(numbers), Collections.unmodifiableMap(also)));
        BitSet taken = new BitSet(END);
        for (int n : given) if (n >= 0 && n < END) taken.set(n);
        java.util.Set<Integer> takenBeyond = new java.util.HashSet<>();
        int top = BEYOND;
        // every number the world was saved with is somebody's, whether they are here now or not
        for (var e : saved.numbers.entrySet()) {
            int n = e.getValue();
            boolean free = n >= BEYOND ? takenBeyond.add(n) : n > 0 && n < END && !taken.get(n);
            if (!free) {
                w.refused.add(e.getKey() + "=" + n);
                continue;
            }
            if (n < BEYOND) taken.set(n);
            else top = Math.max(top, n + 1);
            numbers.put(e.getKey(), n);
        }
        for (var e : saved.also.entrySet()) {
            int n = e.getValue();
            if (n <= 0 || n >= END || taken.get(n)) continue;
            taken.set(n);
            also.put(e.getKey(), n);
        }
        IntPredicate lowFree = n -> !taken.get(n) && !space.never.test(n) && !blocked.test(n);
        List<Map.Entry<String, Entry>> later = new ArrayList<>();
        for (var e : byName.entrySet()) {
            if (numbers.containsKey(e.getKey())) continue;
            Entry entry = e.getValue();
            int n = entry.before;
            // an old mod's keeps the number of the start, so in a new world nothing moves; a modern one only what an older world was saved with
            boolean keeps = !entry.modern || older || entry.place == Place.BEYOND || entry.place == Place.DOWN;
            if (keeps && n >= BEYOND && takenBeyond.add(n)) top = Math.max(top, n + 1);
            else if (keeps && n > 0 && n < END && !taken.get(n) && (n >= space.lowEnd && entry.place != Place.DOWN || !blocked.test(n))) taken.set(n);
            else {
                later.add(e);
                continue;
            }
            numbers.put(e.getKey(), n);
        }
        int low = space.lowFirst, plain = space.lowEnd, down = space.limit - 1;
        for (var e : later) {
            Entry entry = e.getValue();
            int n = -1;
            if (entry.place == Place.DOWN) {
                while (down >= space.lowFirst && (taken.get(down) || blocked.test(down))) down--;
                if (down < space.lowFirst) continue;
                n = down;
            }
            if (entry.place == Place.LOW) {
                while (low < space.lowEnd && !lowFree.test(low)) low++;
                if (low < space.lowEnd) n = low;
            }
            if (n < 0 && entry.place != Place.BEYOND) {
                plain = taken.nextClearBit(plain);
                if (plain < END) n = plain;
            }
            if (n < 0) {
                n = top++;
                takenBeyond.add(n);
            } else {
                taken.set(n);
            }
            numbers.put(e.getKey(), n);
            // its old number was refused only because the other table uses it: what the world has saved with it is still found
            if (older && entry.modern && entry.place == Place.LOW && entry.before > 0 && entry.before < END && !taken.get(entry.before)) {
                taken.set(entry.before);
                also.put(e.getKey(), entry.before);
            }
        }
        byName.forEach((name, e) -> {
            if (!numbers.containsKey(name)) return;
            int n = numbers.get(name);
            int code = e.modern ? -(e.handle + 1) : e.handle + 1;
            (e.modern ? w.modern : w.own)[e.handle] = n;
            if (n < END) w.at[n] = code;
            else w.beyond.put(n, code);
            Integer second = also.get(name);
            if (second != null) w.at[second] = code;
            if (n != e.before) w.moved.put(name, new int[] {e.before, n});
            if (n >= space.limit && n < BEYOND) w.over++;
        });
        return w;
    }

    /** The world's number of an old mod's own; one registered after the world opened keeps its number of the start. */
    public int own(int start) {
        int n = start >= 0 && start < own.length ? own[start] : -1;
        return n < 0 ? start : n;
    }

    /** Whether the world gave the thing of this start number a number: then the start number alone says nothing. */
    public boolean knows(int start) {
        return start >= 0 && start < own.length && own[start] >= 0;
    }

    /** The world's number of a modern one, -1 when it has none. */
    public int modern(int place) {
        return place >= 0 && place < modern.length ? modern[place] : -1;
    }

    /** Who has a number: 0 nobody, n + 1 the old mods' own of start number n, -(place + 1) a modern one. */
    public int at(int number) {
        if (number >= 0 && number < END) return at[number];
        if (number < BEYOND) return 0;
        Integer code = beyond.get(number);
        return code == null ? 0 : code;
    }

    /** Everything to save, the names that are gone for now included. */
    public Saved saved() {
        return saved;
    }

    /** Name to number while no world is open and number in this world, of all whose two numbers differ. */
    public Map<String, int[]> moved() {
        return moved;
    }

    /** How many did not fit into the old game's numbers. */
    public int over() {
        return over;
    }

    /** Saved numbers that are none, or somebody else's already. */
    public List<String> refused() {
        return refused;
    }
}
