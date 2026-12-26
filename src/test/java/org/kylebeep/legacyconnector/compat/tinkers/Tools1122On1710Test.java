package org.kylebeep.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A tool's components as strings of the parts each takes. */
class Tools1122On1710Test {
    private static List<Character> arrange(String parts, String... components) {
        return Tools1122On1710.arrange(List.of(components), parts.chars().mapToObj(c -> (char) c).toList(), (c, p) -> c.indexOf(p) >= 0);
    }

    @Test
    void partsMayLieInAnySlot() {
        assertEquals(List.of('r', 'b', 'b', 't'), arrange("btrb", "r", "b", "b", "t"));
    }

    @Test
    void aPartThatFitsTwicePlacesTheOtherOneToo() {
        // the first choice for "ab" has to be taken back
        assertEquals(List.of('b', 'a'), arrange("ab", "ab", "a"));
    }

    @Test
    void theCountMustMatch() {
        assertNull(arrange("rb", "r", "b", "b"));
        assertNull(arrange("rbb", "r", "b"));
        assertNull(arrange("rx", "r", "b"));
    }
}
