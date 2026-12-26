package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import legacyconnector.v1_6_4.net.minecraft.util.IdRegistry.Kind;
import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import org.kylebeep.legacyconnector.core.numbers.SavedNumbers;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyItemHolder;
import org.kylebeep.legacyconnector.core.numbers.WorldNumbers;

/**
 * The world's numbers for the mods of one version before 1.7 ({@link Ids}). Their own blocks and items have the numbers their configs say, as in the
 * original, so nothing of them is saved. What those versions did not know (blocks and items of the modern game, of modern mods and of other old versions'
 * mods) has a number the layer chose, and that one belongs to the world: the mods save it bare.
 */
public final class NumbersIdEra implements SavedNumbers.Lane {
    /** Something of these a mod asked for, which then stands in {@code Block.blocksList} and {@code Item.itemsList}: mods look a saved number up there. */
    private static final String BLOCKS_SHOWN = "block shown", ITEMS_SHOWN = "item shown";
    private static final WorldNumbers.Space BLOCKS = new WorldNumbers.Space(1, Kind.BLOCK.size, Kind.BLOCK.size, n -> false);
    private static final WorldNumbers.Space ITEMS = new WorldNumbers.Space(Kind.BLOCK.size, Kind.BLOCK.size, Kind.ITEM.size, n -> false);
    /** The modern game's own blocks and items come first in the registries, at the same places in every pack. */
    private static final int GAMES_BLOCKS = 1061, GAMES_ITEMS = 1400;

    private final String version;

    public NumbersIdEra(String version) {
        this.version = version;
    }

    @Override
    public String version() {
        return version;
    }

    // ------------------------------------------------------------------ names and first numbers

    /**
     * The name a block or an item has in the tables, null when it has none: its registered one. What stands for blocks or items of the modern game under a
     * mod's name, because the mod left its copies of them out, goes by the modern one's: it is only made when it is asked for, the tables before that.
     */
    public static String nameOf(Object o) {
        if (o instanceof Block b) {
            String name = BlockBridge.nameOf(b);
            if (b.mcc$vanilla == null || !(b.mcc$vanilla.modern() instanceof net.minecraft.world.level.block.Block modern) || !standIn(name, b.mcc$vanilla)) return name;
            return BlockBridge.rawLegacyBlock(modern.defaultBlockState()) == b ? BuiltInRegistries.BLOCK.getKey(modern).toString() : name;
        }
        Item i = (Item) o;
        String name = ItemBridge.nameOf(i);
        if (i == null || i.mcc$vanilla == null || !(i.mcc$vanilla.modern() instanceof net.minecraft.world.item.Item modern) || !standIn(name, i.mcc$vanilla)) return name;
        return ItemBridge.ofCode(-(BuiltInRegistries.ITEM.getId(modern) + 1)) == i ? BuiltInRegistries.ITEM.getKey(modern).toString() : name;
    }

    private static boolean standIn(String name, VanillaInfo info) {
        return name != null && info.legacyId() < 0 && !name.startsWith("minecraft:");
    }

    /**
     * The number a block or an item gets when no world says another: as far as possible the same in every game, whichever is asked for first. A mod may
     * keep a number it asks for while it loads, and then the world that opens later should say the same one.
     */
    public static int first(Object o) {
        if (o instanceof Block b) {
            return b.mcc$vanilla == null || !(b.mcc$vanilla.modern() instanceof net.minecraft.world.level.block.Block modern) ? first(nameOf(o), -1, true)
                    : first(nameOf(o), BuiltInRegistries.BLOCK.getId(modern), true);
        }
        Item i = (Item) o;
        return i.mcc$vanilla == null || !(i.mcc$vanilla.modern() instanceof net.minecraft.world.item.Item modern) ? first(nameOf(o), -1, false)
                : first(nameOf(o), BuiltInRegistries.ITEM.getId(modern), false);
    }

    static int first(String name, int place, boolean block) {
        int top = (block ? Kind.BLOCK : Kind.ITEM).size - 1, games = block ? GAMES_BLOCKS : GAMES_ITEMS;
        if (name == null) return -1;
        if (name.startsWith("minecraft:") && place > 0 && place < games) return top - place;
        return top - games - Math.floorMod(name.hashCode(), block ? 1900 : 6500);
    }

    /** What has this number in a world's table, null for nothing. */
    public static Object at(WorldNumbers table, int id, boolean block) {
        int code = table.at(id);
        return code == 0 ? null : block ? BlockBridge.ofCode(code) : ItemBridge.ofCode(code);
    }

    // ------------------------------------------------------------------ the world's tables

    @Override
    public Map<String, WorldNumbers> build(Map<String, WorldNumbers.Saved> saved, boolean older) {
        Map<Integer, Object> ownBlocks = Ids.numbered(version, Kind.BLOCK, false), ownItems = Ids.numbered(version, Kind.ITEM, false);
        // a number below 4096 is a block's and its item's
        IntPredicate blocked = n -> ownBlocks.containsKey(n) || ownItems.containsKey(n);
        if (older) saved = earlier(saved);
        WorldNumbers.Saved savedBlocks = without(saved.get("block"), blocked), savedItems = without(saved.get("item"), blocked);
        // a name both tables have is a block and its item, which has a number of its own (bark has the block's)
        Set<String> asItems = new HashSet<>(savedItems.numbers().keySet());
        // (as it was saved: a block whose number a config claims now is still a block and gets another)
        if (saved.get("block") != null) asItems.removeAll(saved.get("block").numbers().keySet());
        WorldNumbers blocks = WorldNumbers.build(BLOCKS, blocks(ownBlocks, asItems, started(Kind.BLOCK)), savedBlocks, older, blocked);
        WorldNumbers items = WorldNumbers.build(ITEMS, items(ownItems, names(ownBlocks), blocks.saved().numbers().keySet(), savedItems.numbers().keySet(), started(Kind.ITEM)), savedItems, older, blocked);
        Map<String, WorldNumbers> out = new LinkedHashMap<>();
        out.put("block", blocks);
        out.put("item", items);
        out.put(BLOCKS_SHOWN, WorldNumbers.build(BLOCKS, List.of(), of(saved.get(BLOCKS_SHOWN), blocks), older, n -> false));
        out.put(ITEMS_SHOWN, WorldNumbers.build(ITEMS, List.of(), of(saved.get(ITEMS_SHOWN), items), older, n -> false));
        return out;
    }

    /**
     * A world played with a build from before the tables: what mods asked for while they loaded has the number that build gave it ({@link Ids#earlier}).
     * What they asked for later had one nothing recorded: it depended on the play, or on the order of the furnace list, which is another at every start.
     */
    private Map<String, WorldNumbers.Saved> earlier(Map<String, WorldNumbers.Saved> saved) {
        Map<String, Integer> blocks = new LinkedHashMap<>(), items = new LinkedHashMap<>();
        Ids.earlier(version, true).forEach((o, n) -> {
            if (nameOf(o) != null) (o instanceof Block ? blocks : items).put(nameOf(o), n);
        });
        List<String> elsewhere = new ArrayList<>();
        Ids.earlier(version, false).forEach((o, n) -> elsewhere.add(nameOf(o) + " (" + n + ")"));
        if (!elsewhere.isEmpty()) org.slf4j.LoggerFactory.getLogger("LegacyConnector/Numbers").error("In this world mods' own blocks and items had other numbers than their configs"
                + " say, because the layer had given those away: {}. They have the configs' numbers now, so what was saved by the old ones may be something else", elsewhere);
        Map<String, WorldNumbers.Saved> out = new LinkedHashMap<>(saved);
        for (String name : new String[] {"block", BLOCKS_SHOWN}) out.putIfAbsent(name, new WorldNumbers.Saved(blocks, Map.of()));
        for (String name : new String[] {"item", ITEMS_SHOWN}) out.putIfAbsent(name, new WorldNumbers.Saved(items, Map.of()));
        return out;
    }

    /** Numbers a mod's config claims now are not the world's any more: 1.6.4 and older went by the config alone. */
    private static WorldNumbers.Saved without(WorldNumbers.Saved saved, IntPredicate blocked) {
        if (saved == null) return WorldNumbers.Saved.NONE;
        Map<String, Integer> out = new LinkedHashMap<>(saved.numbers());
        if (out.values().removeIf(blocked::test)) org.slf4j.LoggerFactory.getLogger("LegacyConnector/Numbers").warn(
                "Mods' own numbers now include {} this world had given to other blocks and items: those get new ones", saved.numbers().size() - out.size());
        return new WorldNumbers.Saved(out, Map.of());
    }

    /** What a mod asked for, by the numbers of the table. */
    private static WorldNumbers.Saved of(WorldNumbers.Saved shown, WorldNumbers table) {
        if (shown == null) return WorldNumbers.Saved.NONE;
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String name : shown.numbers().keySet()) {
            Integer n = table.saved().numbers().get(name);
            if (n != null) out.put(name, n);
        }
        return new WorldNumbers.Saved(out, Map.of());
    }

    private static Set<String> names(Map<Integer, Object> numbered) {
        Set<String> out = new HashSet<>();
        for (Object o : numbered.values()) if (!(o instanceof String)) out.add(nameOf(o));
        return out;
    }

    /** What mods asked for while they loaded, with the numbers they were told. */
    private Map<String, Integer> started(Kind kind) {
        Map<String, Integer> out = new LinkedHashMap<>();
        Ids.started(version).forEach((o, n) -> {
            if (o instanceof Block == (kind == Kind.BLOCK) && nameOf(o) != null) out.put(nameOf(o), n);
        });
        return out;
    }

    private static List<WorldNumbers.Entry> blocks(Map<Integer, Object> numbered, Set<String> asItems, Map<String, Integer> started) {
        Set<String> own = names(numbered);
        Set<String> later = new HashSet<>();
        List<WorldNumbers.Entry> games = new ArrayList<>(), out = new ArrayList<>();
        for (var modern : BuiltInRegistries.BLOCK) {
            var id = BuiltInRegistries.BLOCK.getKey(modern);
            int place = BuiltInRegistries.BLOCK.getId(modern);
            if (modern instanceof LegacyBlockAdapter) continue;
            if (BlockBridge.old(modern)) {
                // the later old versions had it: one block for several of today's (log2), under its old name
                Block b = BlockBridge.ofCode(-(place + 1));
                if (b == null || b.mcc$vanilla == null || !later.add(nameOf(b))) continue;
                int first = b.mcc$vanilla.modern() instanceof net.minecraft.world.level.block.Block m ? BuiltInRegistries.BLOCK.getId(m) : place;
                add(games, nameOf(b), true, BlockBridge.ofCode(-(first + 1)) == b ? first : place, own, asItems, started, true);
                continue;
            }
            add(id.getNamespace().equals("minecraft") ? games : out, id.toString(), true, place, taken(own, id.toString(), numbered, () -> BlockBridge.ofCode(-(place + 1))), asItems, started, true);
        }
        for (var e : BlockBridge.numbered()) if (!e.modern()) add(out, e.name(), false, e.handle(), own, asItems, started, true);
        return sorted(games, out, started);
    }

    private static List<WorldNumbers.Entry> items(Map<Integer, Object> numbered, Set<String> ownBlocks, Set<String> blocks, Set<String> saved, Map<String, Integer> started) {
        Set<String> own = names(numbered);
        Set<String> later = new HashSet<>();
        List<WorldNumbers.Entry> games = new ArrayList<>(), out = new ArrayList<>();
        for (var modern : BuiltInRegistries.ITEM) {
            if (modern == Items.AIR || modern instanceof LegacyItemHolder) continue;
            if (ItemBridge.old(modern)) {
                int place = BuiltInRegistries.ITEM.getId(modern);
                Item i = ItemBridge.ofCode(-(place + 1));
                if (i == null || i.mcc$vanilla == null || !later.add(nameOf(i))) continue;
                // a block's item goes with the block, but for a world that has a number for it
                if (i instanceof ItemBlock ib && ib.mcc$block() != null && !saved.contains(nameOf(i))) {
                    String block = nameOf(ib.mcc$block());
                    if (blocks.contains(block) || ownBlocks.contains(block)) continue;
                }
                int first = i.mcc$vanilla.modern() instanceof net.minecraft.world.item.Item m ? BuiltInRegistries.ITEM.getId(m) : place;
                add(games, nameOf(i), true, ItemBridge.ofCode(-(first + 1)) == i ? first : place, own, Set.of(), started, false);
                continue;
            }
            if (modern instanceof net.minecraft.world.item.BlockItem bi && blocks.contains(BuiltInRegistries.BLOCK.getKey(bi.getBlock()).toString())) continue;
            var id = BuiltInRegistries.ITEM.getKey(modern);
            int place = BuiltInRegistries.ITEM.getId(modern);
            add(id.getNamespace().equals("minecraft") ? games : out, id.toString(), true, place, taken(own, id.toString(), numbered, () -> ItemBridge.ofCode(-(place + 1))), Set.of(), started, false);
        }
        for (var e : ItemBridge.numbered()) {
            if (e.modern()) continue;
            if (ItemBridge.ofCode(e.handle() + 1) instanceof ItemBlock ib && ib.mcc$block() != null) {
                String block = BlockBridge.nameOf(ib.mcc$block());
                if (blocks.contains(block) || ownBlocks.contains(block)) continue;
            }
            add(out, e.name(), false, e.handle(), own, Set.of(), started, false);
        }
        return sorted(games, out, started);
    }

    /**
     * The names a thing of the modern game must not have: none when only its name is one of the old game's own. The old game's stone_stairs were
     * the cobblestone ones, today's are others and have no number yet.
     */
    private static Set<String> taken(Set<String> own, String name, Map<Integer, Object> numbered, java.util.function.Supplier<Object> thing) {
        if (!own.contains(name)) return own; // the old view of it is only made for a name both have
        Object o = thing.get();
        for (Object n : numbered.values()) if (n == o) return own;
        return Set.of();
    }

    private static void add(List<WorldNumbers.Entry> to, String name, boolean modern, int handle, Set<String> own, Set<String> not, Map<String, Integer> started, boolean block) {
        if (own.contains(name) || not.contains(name)) return;
        to.add(new WorldNumbers.Entry(name, modern, handle, started.getOrDefault(name, first(name, modern ? handle : -1, block)), WorldNumbers.Place.DOWN));
    }

    /** First what a mod knows a number of already, then the game's own, then the rest by name, so that no order of loading decides who gets a number. */
    private static List<WorldNumbers.Entry> sorted(List<WorldNumbers.Entry> games, List<WorldNumbers.Entry> rest, Map<String, Integer> started) {
        rest.sort(java.util.Comparator.comparing(WorldNumbers.Entry::name));
        games.addAll(rest);
        games.sort(java.util.Comparator.comparing(e -> !started.containsKey(e.name())));
        return games;
    }

    @Override
    public void use(Map<String, WorldNumbers> tables, boolean tell) {
        // no event: these versions had none
        if (tables == null) {
            Ids.useWorld(version, null, null, Map.of());
            return;
        }
        WorldNumbers blocks = tables.get("block"), items = tables.get("item");
        Map<Object, Integer> shown = new IdentityHashMap<>();
        for (int n : tables.get(BLOCKS_SHOWN).saved().numbers().values()) put(shown, at(blocks, n, true), n);
        for (int n : tables.get(ITEMS_SHOWN).saved().numbers().values()) put(shown, at(items, n, false), n);
        Ids.started(version).keySet().forEach(o -> {
            Integer n = (o instanceof Block ? blocks : items).saved().numbers().get(nameOf(o));
            if (n != null) shown.put(o, n);
        });
        Ids.useWorld(version, blocks, items, shown);
    }

    private static void put(Map<Object, Integer> shown, Object o, int n) {
        if (o != null) shown.put(o, n);
    }

    @Override
    public Map<String, Map<String, Integer>> growing() {
        return Map.of(BLOCKS_SHOWN, shown(Kind.BLOCK), ITEMS_SHOWN, shown(Kind.ITEM));
    }

    private Map<String, Integer> shown(Kind kind) {
        Map<String, Integer> out = new LinkedHashMap<>();
        Ids.numbered(version, kind, true).forEach((n, o) -> {
            String name = nameOf(o);
            if (name != null) out.put(name, n);
        });
        return out;
    }
}
