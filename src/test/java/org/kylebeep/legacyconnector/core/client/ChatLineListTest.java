package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Mods keep lines of the old chat and look for them again, take them out and put their own in. */
class ChatLineListTest {
    private record Line(String text) {}

    private static final class Old {
        final String text;

        Old(String text) {
            this.text = text;
        }
    }

    private final List<Line> modern = new ArrayList<>(List.of(new Line("c"), new Line("b"), new Line("b")));
    private int changes;
    private final ChatLineList<Line, Old> lines = new ChatLineList<>(() -> modern, l -> new Old(l.text()), o -> new Line(o.text), () -> changes++);

    @Test void aLineIsTheSameObjectEachTime() {
        assertSame(lines.get(1), lines.get(1));
        assertNotSame(lines.get(1), lines.get(2), "two lines of the same words are two lines");
    }

    @Test void removingAKeptLineTakesThatOneOut() {
        Old kept = lines.get(2);
        Line other = modern.get(1);
        assertTrue(lines.removeAll(List.of(kept)));
        assertEquals(2, modern.size());
        assertSame(other, modern.get(1));
        assertEquals(1, changes);
        assertFalse(lines.remove(kept), "it is gone");
    }

    @Test void aLineOfAModStaysItsObject() {
        Old own = new Old("own");
        lines.add(0, own);
        assertEquals("own", modern.get(0).text());
        assertSame(own, lines.get(0));
        assertTrue(lines.removeIf(l -> l == own));
        assertEquals("c", modern.get(0).text());
    }
}
