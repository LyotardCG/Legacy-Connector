package org.kylebeep.legacyconnector.core.numbers;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.numbers.WorldNumbers.Entry;
import org.kylebeep.legacyconnector.core.numbers.WorldNumbers.Place;
import org.kylebeep.legacyconnector.core.numbers.WorldNumbers.Saved;

/** The numbers of one world: who keeps one, who gets a new one and where. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class WorldNumbersTest {
    private static final WorldNumbers.Space SPACE = new WorldNumbers.Space(423, 4096, 32000, n -> n >= 2256 && n <= 2267);

    private static WorldNumbers build(List<Entry> entries, Saved saved, boolean older) {
        return WorldNumbers.build(SPACE, entries, saved, older, n -> false);
    }

    private static Entry own(String name, int start) {
        return new Entry(name, false, start, start, Place.PLAIN);
    }

    private static Entry modern(String name, int place) {
        return new Entry(name, true, place, 20000 + place, Place.PLAIN);
    }

    @Test
    void aNewWorldKeepsTheNumbersOfTheStart() {
        WorldNumbers w = build(List.of(own("a:x", 4096), own("a:y", 4097), modern("m:z", 5)), Saved.NONE, false);
        assertEquals(4096, w.own(4096));
        assertEquals(4097, w.own(4097));
        assertEquals(4098, w.modern(5), "the next free one, not 20000 and more");
        assertEquals(-6, w.at(4098));
        assertEquals(4097, w.at(4096));
        assertEquals(Map.of("m:z", List.of(20005, 4098)), Map.of("m:z", List.of(w.moved().get("m:z")[0], w.moved().get("m:z")[1])));
        assertEquals(1, w.moved().size());
    }

    @Test
    void theWorldsNumbersWinWhenModsWereAddedOrTheOrderChanged() {
        Saved saved = build(List.of(own("a:x", 4096), own("b:y", 4097)), Saved.NONE, false).saved();
        WorldNumbers w = build(List.of(own("new:n", 4096), own("b:y", 4097), own("a:x", 4098)), saved, false);
        assertEquals(4096, w.own(4098));
        assertEquals(4097, w.own(4097));
        assertEquals(4098, w.own(4096));
        assertEquals(4099, w.at(4096), "4096 is a:x's, whose start number is 4098");
    }

    /** What the versions before 1.7 did not know: the number they were told at first, else the highest free one, never one a mod's config claims. */
    @Test
    void theHighestFreeNumberDown() {
        var space = new WorldNumbers.Space(1, 11, 11, n -> false);
        var entries = List.of(new Entry("m:a", true, 1, 9, Place.DOWN), new Entry("m:b", true, 2, 9, Place.DOWN), new Entry("m:c", true, 3, 8, Place.DOWN),
                new Entry("m:d", true, 4, -1, Place.DOWN));
        WorldNumbers w = WorldNumbers.build(space, entries, Saved.NONE, false, n -> n == 8);
        assertEquals(Map.of("m:a", 9, "m:b", 10, "m:c", 7, "m:d", 6), w.saved().numbers());
        var more = List.of(new Entry("m:a", true, 1, 2, Place.DOWN), new Entry("m:b", true, 2, 2, Place.DOWN), new Entry("m:c", true, 3, 3, Place.DOWN));
        WorldNumbers full = WorldNumbers.build(new WorldNumbers.Space(1, 4, 4, n -> false), more, Saved.NONE, false, n -> n == 3);
        assertEquals(java.util.Set.of(1, 2), new HashSet<>(full.saved().numbers().values()), "the rest has none");
        assertEquals(2, full.saved().numbers().size());
    }

    @Test
    void theNumberOfWhatIsGoneIsNobodyElses() {
        Saved saved = build(List.of(own("a:x", 4096), own("b:y", 4097)), Saved.NONE, false).saved();
        WorldNumbers without = build(List.of(own("b:y", 4096), own("c:z", 4097)), saved, false);
        assertEquals(4097, without.own(4096));
        assertEquals(4098, without.own(4097));
        assertEquals(0, without.at(4096));
        assertTrue(without.knows(4096));
        assertEquals(4096, build(List.of(own("a:x", 4100)), without.saved(), false).own(4100), "back again");
    }

    @Test
    void anOlderWorldKeepsTheNumbersItWasSavedWith() {
        Entry slab = new Entry("minecraft:new_slab", true, 9, 20009, Place.LOW);
        WorldNumbers w = build(List.of(own("a:x", 4096), modern("m:z", 5), modern("m:far", 15000), modern("m:most", 45535), slab), Saved.NONE, true);
        assertEquals(20005, w.modern(5));
        assertEquals(35000, w.modern(15000), "above 32767 too");
        assertEquals(4097, w.modern(45535), "65535 is no number");
        assertEquals(20009, w.modern(9), "a block's item too, which has one below 4096 in a new world");
        assertEquals(-10, w.at(20009));
        assertEquals(0, w.at(423));
        WorldNumbers again = build(List.of(slab, own("a:x", 4096)), w.saved(), false);
        assertEquals(-10, again.at(20009));
        assertEquals(35000, again.saved().numbers().get("m:far"));
    }

    /** An older world's low number that the other table (blocks for items) uses: a new one is written, the old one is still read. One that had none has none. */
    @Test
    void anOldNumberTheOtherTableUsesIsStillRead() {
        Entry slab = new Entry("minecraft:new_slab", true, 9, 500, Place.LOW), none = new Entry("minecraft:none", true, 10, -1, Place.LOW),
                air = new Entry("minecraft:zero", true, 11, 0, Place.LOW);
        WorldNumbers w = WorldNumbers.build(SPACE, List.of(slab, none, air), Saved.NONE, true, n -> n == 500);
        assertNotEquals(500, w.modern(9));
        assertEquals(-10, w.at(w.modern(9)));
        assertEquals(-10, w.at(500));
        assertEquals(0, w.at(0));
        assertEquals(Map.of("minecraft:new_slab", 500), w.saved().also());
        assertEquals(-10, build(List.of(slab), w.saved(), false).at(500), "and after the next start");
    }

    @Test
    void theOldGamesNumbersAreUsedUpFirstAnd65535Never() {
        List<Entry> many = new ArrayList<>();
        for (int i = 0; i < 70000; i++) many.add(modern("m:" + i, i));
        WorldNumbers w = build(many, Saved.NONE, false);
        for (int i = 0; i < 32000 - 4096; i++) assertEquals(4096 + i, w.modern(i));
        assertEquals(32000, w.modern(32000 - 4096));
        assertEquals(0, w.at(65535));
        var seen = new HashSet<Integer>();
        for (int i = 0; i < 70000; i++) {
            assertTrue(seen.add(w.modern(i)));
            assertEquals(-(i + 1), w.at(w.modern(i)));
            assertNotEquals(65535, w.modern(i));
        }
        assertEquals(65535 - 32000, w.over());
        assertTrue(w.modern(69999) >= WorldNumbers.BEYOND);
    }

    @Test
    void blocksOfTheModernGameGoAmongTheOldBlockNumbersWhileThereAreAny() {
        List<Entry> blocks = new ArrayList<>();
        for (int i = 0; i < 4000; i++) blocks.add(new Entry("minecraft:b" + i, true, i, 1_000_000 + i, Place.LOW));
        WorldNumbers w = WorldNumbers.build(SPACE, blocks, Saved.NONE, false, n -> n == 500);
        assertEquals(423, w.modern(0));
        for (int never : new int[] {500, 2256, 2260, 2267}) assertEquals(0, w.at(never));
        assertEquals(4096, w.modern(4096 - 423 - 12 - 1));
    }

    @Test
    void aNumberThatIsNoneOrThereTwiceIsGivenAnew() {
        var numbers = new java.util.LinkedHashMap<String, Integer>();
        numbers.put("a:x", 4096);
        numbers.put("a:y", 4096);
        numbers.put("a:z", 65535);
        numbers.put("a:n", -4);
        WorldNumbers w = build(List.of(own("a:x", 4100), own("a:y", 4101), own("a:z", 4102), own("a:n", 4103)), new Saved(numbers, Map.of()), false);
        assertEquals(4096, w.own(4100));
        assertEquals(4101, w.own(4101));
        assertEquals(4102, w.own(4102));
        assertEquals(4103, w.own(4103));
        assertEquals(List.of("a:y=4096", "a:z=65535", "a:n=-4"), w.refused());
    }

    @Test
    void whatIsRegisteredLaterKeepsItsNumber() {
        WorldNumbers w = build(List.of(own("a:x", 4096)), Saved.NONE, false);
        assertEquals(4200, w.own(4200));
        assertFalse(w.knows(4200));
        assertEquals(-1, w.modern(7));
    }
}
