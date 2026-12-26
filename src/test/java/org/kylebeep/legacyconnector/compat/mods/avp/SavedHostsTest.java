package org.kylebeep.legacyconnector.compat.mods.avp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** #337: host lists an older version of the layer cut to one mob are the mod's own again; any other list stays. */
class SavedHostsTest {
    /** Shaped like the mod's own entry. */
    public static final class Entry {
        private final String adult;
        private Set<String> hosts;

        Entry(String adult, String... hosts) {
            this.adult = adult;
            this.hosts = Set.of(hosts);
        }

        public String getAdult() {
            return adult;
        }

        public Set<String> getHosts() {
            return hosts;
        }
    }

    private static final Set<String> ALL = Set.of("minecraft:allay", "minecraft:cow", "minecraft:pig");
    private final List<Entry> own = List.of(new Entry("avp:matriarch", ALL.toArray(new String[0])), new Entry("avp:boiler", "minecraft:creeper"));
    private int copies;

    private List<String> repair(Entry... saved) throws Exception {
        return SavedHosts.complete(List.of(saved), own, n -> n.equals("minecraft:allay") || n.equals("minecraft:warden"), () -> copies++);
    }

    @Test
    void theFileOfTheFaultyVersionGetsTheWholeList() throws Exception {
        Entry queen = new Entry("avp:matriarch", "minecraft:allay"), boiler = new Entry("avp:boiler", "minecraft:creeper");
        assertEquals(List.of("avp:matriarch"), repair(queen, boiler));
        assertEquals(ALL, queen.getHosts());
        assertEquals(Set.of("minecraft:creeper"), boiler.getHosts());
        assertEquals(1, copies);
    }

    @Test
    void wholeAndEditedListsStay() throws Exception {
        Entry whole = new Entry("avp:matriarch", ALL.toArray(new String[0])), cow = new Entry("avp:matriarch", "minecraft:cow"),
                two = new Entry("avp:matriarch", "minecraft:allay", "minecraft:cow"), none = new Entry("avp:matriarch"),
                moved = new Entry("avp:boiler", "minecraft:allay");
        assertEquals(List.of(), repair(whole, cow, two, none, moved));
        assertEquals(Set.of("minecraft:cow"), cow.getHosts());
        assertEquals(2, two.getHosts().size());
        assertEquals(Set.of("minecraft:allay"), moved.getHosts());
        assertEquals(0, copies);
    }

    @Test
    void aListShortenedAfterTheRepairStays(@TempDir Path config) throws Exception {
        Path file = Files.createDirectories(config.resolve("avp")).resolve("config.json");
        Files.writeString(file, "as it was");
        Entry first = new Entry("avp:matriarch", "minecraft:allay"), later = new Entry("avp:matriarch", "minecraft:allay");
        SavedHosts.repair(config, "minecraft:allay"::equals, () -> new SavedHosts.Lists(List.of(first), own));
        assertEquals(ALL, first.getHosts());
        assertEquals("as it was", Files.readString(file.resolveSibling("config.json.before-repair")));
        Files.writeString(file, "whole lists"); // the mod saves in its postInit
        SavedHosts.saved(config);
        SavedHosts.repair(config, "minecraft:allay"::equals, () -> new SavedHosts.Lists(List.of(later), own));
        assertEquals(Set.of("minecraft:allay"), later.getHosts());
    }

    @Test
    void aFileTheModIsAboutToFillIsNotedToo(@TempDir Path config) throws Exception {
        Path file = Files.createDirectories(config.resolve("avp")).resolve("config.json");
        Files.writeString(file, "{}");
        SavedHosts.repair(config, "minecraft:allay"::equals, () -> new SavedHosts.Lists(null, List.of()));
        SavedHosts.saved(config);
        assertTrue(Files.exists(file.resolveSibling(SavedHosts.NOTE)));
        assertFalse(Files.exists(file.resolveSibling("config.json.before-repair")));
    }

    /** The game ended between the repair and the mod's own save, or the mod could not write its file. */
    @Test
    void aStartThatDidNotSaveRepairsAgain(@TempDir Path config) throws Exception {
        Path file = Files.createDirectories(config.resolve("avp")).resolve("config.json");
        Files.writeString(file, "as it was");
        for (boolean ended : new boolean[] {true, false}) {
            Entry entry = new Entry("avp:matriarch", "minecraft:allay");
            SavedHosts.repair(config, "minecraft:allay"::equals, () -> new SavedHosts.Lists(List.of(entry), own));
            assertEquals(ALL, entry.getHosts());
            if (!ended) SavedHosts.saved(config);
            assertFalse(Files.exists(file.resolveSibling(SavedHosts.NOTE)));
        }
    }
}
