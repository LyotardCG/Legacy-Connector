package org.kylepitcock.legacyconnector.core.report;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProbeTextTest {
    @Test
    void classChainStopsAtObject() {
        assertEquals("java.util.ArrayList <- java.util.AbstractList <- java.util.AbstractCollection", ProbeText.classChain(java.util.ArrayList.class));
        assertEquals("(none)", ProbeText.classChain(null));
    }

    @Test
    void truncateKeepsOneLineAndSaysHowMuchWasCut() {
        assertEquals("a b", ProbeText.truncate("a\nb", 10));
        assertTrue(ProbeText.truncate("x".repeat(50), 10).endsWith("[40 more characters]"));
    }

    @Test
    void grownListsLargestGrowthFirstAndTreatsNewKeysAsFromZero() {
        List<String> g = ProbeText.grown(Map.of("a", 5L, "b", 1L), Map.of("a", 6L, "b", 1L, "c", 10L), 10);
        assertEquals(List.of("c +10", "a +1"), g);
        assertEquals(1, ProbeText.grown(Map.of(), Map.of("x", 3L, "y", 2L), 1).size());
    }

    @Test
    void fileNameKeepsSafeCharactersOnly() {
        assertEquals("block-mod_thing_3_", ProbeText.fileName("block-mod:thing/3?"));
        assertEquals("probe", ProbeText.fileName(".."));
        assertEquals("probe", ProbeText.fileName(null));
        assertEquals(120, ProbeText.fileName("x".repeat(300)).length());
    }

    @Test
    void legacyVersionFromPackage() {
        assertEquals("", ProbeText.legacyVersionOf(String.class));
    }
}
