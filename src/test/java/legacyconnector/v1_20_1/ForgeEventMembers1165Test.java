package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Forge 36 event members NeoForge reshaped, answered by ForgeApi1201 (forge-call-rewrites.tsv). */
class ForgeEventMembers1165Test {
    /**
     * WorldEvent.PotentialSpawns.getList(): listeners change the list in place (InControl adds and removes), NeoForge's is a read-only view with
     * addSpawnerData/removeSpawnerData; the write-through list behind potentialSpawnsList (spawn entries need a bootstrapped game, so strings here).
     */
    @Test
    void writeThroughListChangesTheBackingList() {
        List<String> backing = new ArrayList<>();
        List<String> list = ForgeApi1201.writeThrough(() -> Collections.unmodifiableList(backing), backing::add, backing::remove);
        list.add("zombie");
        list.add("skeleton");
        assertEquals(List.of("zombie", "skeleton"), backing);
        assertEquals("zombie", list.remove(0));
        assertEquals(List.of("skeleton"), backing);
        assertEquals(1, list.size());
        assertThrows(UnsupportedOperationException.class, () -> list.add(0, "spider"), "only at the end, as addSpawnerData does");
    }
}
