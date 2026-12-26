package org.kylebeep.legacyconnector.core.recipe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Crafting recipes that ask for the same grid: which one the grid makes, and how the result of the other stays obtainable. Plain logic without game
 * classes ({@link SameGridRecipes} reads the game's recipes into it): items are any objects with {@code equals}.
 *
 * <p>Two recipes clash when some grid fits both and they make different things. Only clashes with at least one legacy recipe count; what modern mods and
 * data packs do among themselves is left as it is. The lower {@link Grid#tier}, then the lower {@link Grid#place}, goes first.
 */
public final class EqualGrids {
    private EqualGrids() {}

    /** An item as an ingredient takes it or a recipe makes it; {@code data} is what tells its subtypes apart, null: any of them. */
    public record Key(Object item, Object data) {
        boolean overlaps(Key o) {
            return item.equals(o.item) && (data == null || o.data == null || data.equals(o.data));
        }

        boolean covers(Key o) {
            return item.equals(o.item) && (data == null || data.equals(o.data));
        }
    }

    /** What one cell takes; an empty cell takes nothing. */
    public static final class Cell {
        public static final Cell EMPTY = new Cell(List.of());
        private final Map<Object, List<Key>> keys = new LinkedHashMap<>();

        public Cell(List<Key> taken) {
            for (Key k : taken) keys.computeIfAbsent(k.item, i -> new ArrayList<>(1)).add(k);
        }

        public boolean isEmpty() {
            return keys.isEmpty();
        }

        public Set<Object> items() {
            return keys.keySet();
        }

        boolean overlaps(Cell o) {
            if (isEmpty() || o.isEmpty()) return isEmpty() && o.isEmpty();
            Cell few = keys.size() <= o.keys.size() ? this : o;
            Cell many = few == this ? o : this;
            for (var e : few.keys.entrySet()) {
                List<Key> there = many.keys.get(e.getKey());
                if (there == null) continue;
                for (Key a : e.getValue()) for (Key b : there) if (a.overlaps(b)) return true;
            }
            return false;
        }

        /** Whether this cell takes everything the other one takes. */
        boolean covers(Cell o) {
            if (isEmpty() || o.isEmpty()) return isEmpty() && o.isEmpty();
            if (o.keys.size() > keys.size()) return false;
            for (var e : o.keys.entrySet()) {
                List<Key> here = keys.get(e.getKey());
                if (here == null) return false;
                for (Key wanted : e.getValue()) if (here.stream().noneMatch(k -> k.covers(wanted))) return false;
            }
            return true;
        }
    }

    /**
     * One crafting recipe.
     *
     * @param width     0 for a recipe without a shape, whose cells are then its ingredients
     * @param mirrors   a shaped recipe that also matches mirrored
     * @param stack     the most of the result one stack holds
     * @param tier      lower goes first
     * @param place     the order inside a tier
     * @param family    the legacy version the recipe belongs to, or null for a recipe of the game, a modern mod or a data pack
     */
    public record Grid(String id, int width, int height, boolean mirrors, List<Cell> cells, Key result, int count, int stack, int tier, long place, String family) {
        int filled() {
            int n = 0;
            for (Cell c : cells) if (!c.isEmpty()) n++;
            return n;
        }

        boolean makesTheSame(Grid o) {
            return count == o.count && result.equals(o.result);
        }
    }

    /** {@code give} of {@code from} become {@code get} of {@code to}, in a grid without a shape. */
    public record Exchange(Key from, int give, Key to, int get, String winner, String loser) {}

    /** What becomes of the recipe that goes second. */
    public enum Left {
        /** It still makes its item from ingredients the first recipe does not take. */
        OTHER_INGREDIENTS,
        /** Another recipe makes the same item. */
        OTHER_RECIPE,
        /** An {@link Exchange} was added. */
        EXCHANGE,
        /** The old game had the same clash: both recipes belong to mods of one version, and the second one was out of reach there too. */
        AS_BEFORE,
        /** Nothing makes it in the crafting grid; no safe exchange exists. */
        NOTHING
    }

    public record Clash(Grid first, Grid second, Left left) {}

    /**
     * @param order     the grids' positions: the grid to put where the grid of that index stood
     * @param clashes   every pair, by the recipe that goes second
     * @param exchanges recipes to add
     */
    public record Plan(int[] order, List<Clash> clashes, List<Exchange> exchanges) {}

    public static Plan plan(List<Grid> grids) {
        Map<Integer, Map<Object, List<Integer>>> byItem = index(grids);
        Comparator<Integer> first = Comparator.<Integer>comparingInt(i -> grids.get(i).tier).thenComparingLong(i -> grids.get(i).place).thenComparingInt(i -> i);
        List<int[]> pairs = new ArrayList<>();
        Set<Integer> members = new java.util.TreeSet<>();
        for (int i = 0; i < grids.size(); i++) {
            Grid a = grids.get(i);
            if (a.family == null) continue;
            for (int j : candidates(a, byItem)) {
                Grid b = grids.get(j);
                if (j == i || b.family != null && j < i || a.makesTheSame(b) || !overlap(a, b)) continue;
                boolean aFirst = first.compare(i, j) < 0;
                pairs.add(new int[] {aFirst ? i : j, aFirst ? j : i});
                members.add(i);
                members.add(j);
            }
        }
        int[] order = new int[grids.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        List<Integer> positions = new ArrayList<>(members);
        List<Integer> sorted = new ArrayList<>(members);
        sorted.sort(first);
        for (int i = 0; i < positions.size(); i++) order[positions.get(i)] = sorted.get(i);

        pairs.sort(Comparator.<int[], Integer>comparing(p -> p[1], first).thenComparing(p -> p[0], first));
        Set<Integer> hidden = new HashSet<>();
        for (int[] p : pairs) if (covers(grids.get(p[0]), grids.get(p[1]))) hidden.add(p[1]);
        Map<Key, List<Integer>> makers = new HashMap<>();
        for (int i = 0; i < grids.size(); i++) if (!hidden.contains(i)) makers.computeIfAbsent(grids.get(i).result, k -> new ArrayList<>()).add(i);
        Gains gains = new Gains(grids);
        List<Exchange> exchanges = new ArrayList<>();
        Map<Integer, Left> decided = new HashMap<>();
        for (int[] p : pairs) {
            Grid winner = grids.get(p[0]);
            Grid loser = grids.get(p[1]);
            // the first recipe that hides it decides; the next one is asked when no exchange was possible with it
            if (!hidden.contains(p[1]) || !covers(winner, loser) || decided.getOrDefault(p[1], Left.NOTHING) != Left.NOTHING) continue;
            Left left = Left.NOTHING;
            if (makers.containsKey(loser.result)) left = Left.OTHER_RECIPE;
            else if (winner.family != null && winner.family.equals(loser.family)) {
                if (!decided.containsKey(p[1])) left = Left.AS_BEFORE;
            } else {
                Exchange x = exchange(winner, loser, grids, byItem, exchanges, gains);
                if (x != null) {
                    left = Left.EXCHANGE;
                    exchanges.add(x);
                    gains.add(x.from, x.give, x.to, x.get);
                    makers.computeIfAbsent(x.to, k -> new ArrayList<>()).add(p[1]);
                }
            }
            decided.put(p[1], left);
        }
        List<Clash> clashes = new ArrayList<>();
        for (int[] p : pairs) clashes.add(new Clash(grids.get(p[0]), grids.get(p[1]), decided.getOrDefault(p[1], Left.OTHER_INGREDIENTS)));
        return new Plan(order, clashes, exchanges);
    }

    /** The grid's own ratio, smallest numbers: 4 of the first for 2 of the second is 2 for 1. Null when it does not fit, is taken, or would make items from nothing. */
    private static Exchange exchange(Grid winner, Grid loser, List<Grid> grids, Map<Integer, Map<Object, List<Integer>>> byItem, List<Exchange> made, Gains gains) {
        if (winner.result.item.equals(loser.result.item) && winner.result.overlaps(loser.result)) return null;
        int d = gcd(winner.count, loser.count);
        int give = winner.count / d;
        int get = loser.count / d;
        if (give > 9 || get > loser.stack) return null;
        List<Cell> cells = java.util.Collections.nCopies(give, new Cell(List.of(winner.result)));
        Grid probe = new Grid("", 0, 0, false, cells, loser.result, get, loser.stack, 0, 0, "");
        for (int i : candidates(probe, byItem)) if (overlap(probe, grids.get(i))) return null;
        for (Exchange x : made) if (x.give == give && x.from.overlaps(winner.result)) return null;
        if (gains.wouldGain(loser.result, winner.result, (double) get / give)) return null;
        return new Exchange(winner.result, give, loser.result, get, winner.id, loser.id);
    }

    /**
     * Recipes that turn one kind of item into another ({@code n} of it make {@code m}). An exchange that, followed by some of them, gives back more than went
     * in would make items from nothing: one plank for four of a mod's planks, when two of those make a plank again.
     */
    private static final class Gains {
        private static final int STEPS = 4;
        private final Map<Object, List<Step>> steps = new HashMap<>();

        private record Step(Cell from, Key to, double ratio) {}

        Gains(List<Grid> grids) {
            for (Grid g : grids) {
                Cell only = null;
                boolean one = true;
                for (Cell c : g.cells) {
                    if (c.isEmpty()) continue;
                    if (only == null) only = c;
                    else if (!only.overlaps(c)) one = false;
                }
                if (only == null || !one) continue;
                Step step = new Step(only, g.result, (double) g.count / g.filled());
                for (Object item : only.items()) steps.computeIfAbsent(item, i -> new ArrayList<>(1)).add(step);
            }
        }

        void add(Key from, int give, Key to, int get) {
            steps.computeIfAbsent(from.item, i -> new ArrayList<>(1)).add(new Step(new Cell(List.of(from)), to, (double) get / give));
        }

        boolean wouldGain(Key start, Key goal, double ratio) {
            record At(Key key, double amount, int depth) {}
            Map<Key, Double> best = new HashMap<>();
            ArrayDeque<At> queue = new ArrayDeque<>();
            queue.add(new At(start, ratio, 0));
            while (!queue.isEmpty()) {
                At at = queue.poll();
                if (at.key.overlaps(goal) && at.amount > 1.0 + 1e-9) return true;
                if (at.depth == STEPS) continue;
                Cell held = new Cell(List.of(at.key));
                for (Step s : steps.getOrDefault(at.key.item, List.of())) {
                    if (!s.from.overlaps(held)) continue;
                    double amount = at.amount * s.ratio;
                    Double known = best.get(s.to);
                    if (known != null && known >= amount) continue;
                    best.put(s.to, amount);
                    queue.add(new At(s.to, amount, at.depth + 1));
                }
            }
            return false;
        }
    }

    /** Grid index by number of filled cells, then by every item a cell takes. */
    private static Map<Integer, Map<Object, List<Integer>>> index(List<Grid> grids) {
        Map<Integer, Map<Object, List<Integer>>> out = new HashMap<>();
        for (int i = 0; i < grids.size(); i++) {
            Grid g = grids.get(i);
            Map<Object, List<Integer>> items = out.computeIfAbsent(g.filled(), n -> new HashMap<>());
            Set<Cell> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            for (Cell c : g.cells) {
                if (!seen.add(c)) continue;
                for (Object item : c.items()) {
                    List<Integer> list = items.computeIfAbsent(item, k -> new ArrayList<>(2));
                    if (list.isEmpty() || list.get(list.size() - 1) != i) list.add(i);
                }
            }
        }
        return out;
    }

    /** The grids that take an item of the grid's most particular cell: every grid it shares a crafting with is among them. */
    private static Set<Integer> candidates(Grid g, Map<Integer, Map<Object, List<Integer>>> byItem) {
        Map<Object, List<Integer>> items = byItem.get(g.filled());
        Cell anchor = null;
        for (Cell c : g.cells) if (!c.isEmpty() && (anchor == null || c.items().size() < anchor.items().size())) anchor = c;
        if (items == null || anchor == null) return Set.of();
        Set<Integer> out = new java.util.TreeSet<>();
        for (Object item : anchor.items()) out.addAll(items.getOrDefault(item, List.of()));
        return out;
    }

    /** Whether some grid fits both. */
    static boolean overlap(Grid a, Grid b) {
        if (a.width > 0 && b.width > 0) {
            if (a.width != b.width || a.height != b.height) return false;
            return aligned(a, b, false, false) || (a.mirrors || b.mirrors) && aligned(a, b, true, false);
        }
        return matched(a, b, false);
    }

    /** Whether every grid that fits {@code b} fits {@code a} too. */
    static boolean covers(Grid a, Grid b) {
        if (a.width > 0 && b.width > 0) {
            if (a.width != b.width || a.height != b.height) return false;
            boolean plain = aligned(a, b, false, true);
            boolean mirrored = aligned(a, b, true, true);
            // b as drawn, and b mirrored: a takes them as drawn or, when it mirrors, the other way round
            boolean drawn = plain || a.mirrors && mirrored;
            return drawn && (!b.mirrors || a.mirrors || mirrored);
        }
        // a shape cannot take every arrangement of a recipe without one, except a single item
        if (a.width > 0 && (a.width != 1 || a.height != 1)) return false;
        return matched(a, b, true);
    }

    private static boolean aligned(Grid a, Grid b, boolean mirror, boolean covers) {
        for (int y = 0; y < a.height; y++) {
            for (int x = 0; x < a.width; x++) {
                Cell ca = a.cells.get(y * a.width + x);
                Cell cb = b.cells.get(y * a.width + (mirror ? a.width - 1 - x : x));
                if (!(covers ? ca.covers(cb) : ca.overlaps(cb))) return false;
            }
        }
        return true;
    }

    /** Pairs the filled cells of both up, each once (augmenting paths; a crafting grid is small). */
    private static boolean matched(Grid a, Grid b, boolean covers) {
        List<Cell> as = a.cells.stream().filter(c -> !c.isEmpty()).toList();
        List<Cell> bs = b.cells.stream().filter(c -> !c.isEmpty()).toList();
        if (as.size() != bs.size()) return false;
        int[] taken = new int[bs.size()];
        java.util.Arrays.fill(taken, -1);
        for (int i = 0; i < as.size(); i++) if (!pair(i, as, bs, covers, taken, new boolean[bs.size()])) return false;
        return true;
    }

    private static boolean pair(int i, List<Cell> as, List<Cell> bs, boolean covers, int[] taken, boolean[] seen) {
        for (int j = 0; j < bs.size(); j++) {
            if (seen[j] || !(covers ? as.get(i).covers(bs.get(j)) : as.get(i).overlaps(bs.get(j)))) continue;
            seen[j] = true;
            if (taken[j] < 0 || pair(taken[j], as, bs, covers, taken, seen)) {
                taken[j] = i;
                return true;
            }
        }
        return false;
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }
}
