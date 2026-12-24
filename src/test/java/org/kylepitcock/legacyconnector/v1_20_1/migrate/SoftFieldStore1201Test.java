package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** The side store behind soft-linked fields a mod writes and reads: per object by identity, the default before any write, one static slot. */
class SoftFieldStore1201Test {
    /** Equal to every other instance: the store must still keep each object's own value. */
    private static final class Same {
        @Override
        public boolean equals(Object o) {
            return o instanceof Same;
        }

        @Override
        public int hashCode() {
            return 1;
        }
    }

    @Test
    void eachObjectReadsBackWhatWasWrittenOnIt() {
        String sym = "test/Screen.copyrightX:I";
        Same a = new Same(), b = new Same();
        assertEquals(0, SoftLink1201Runtime.fieldGetI(a, sym), "the default before any write");
        SoftLink1201Runtime.fieldSetI(a, 42, sym);
        SoftLink1201Runtime.fieldSetI(b, 7, sym);
        assertEquals(42, SoftLink1201Runtime.fieldGetI(a, sym));
        assertEquals(7, SoftLink1201Runtime.fieldGetI(b, sym), "by identity, not equals");
        assertEquals(0, SoftLink1201Runtime.fieldGetI(a, "test/Screen.copyrightWidth:I"), "per field");

        String wide = "test/Screen.time:J";
        SoftLink1201Runtime.fieldSetJ(null, 5L, wide);
        assertEquals(5L, SoftLink1201Runtime.fieldGetJ(null, wide), "a static field's slot");
        SoftLink1201Runtime.fieldSetD(a, 1.5, "test/Screen.scale:D");
        assertEquals(1.5, SoftLink1201Runtime.fieldGetD(a, "test/Screen.scale:D"));
        SoftLink1201Runtime.fieldSetF(a, 2.5F, "test/Screen.alpha:F");
        assertEquals(2.5F, SoftLink1201Runtime.fieldGetF(a, "test/Screen.alpha:F"));

        String ref = "test/Screen.splash:Ljava/lang/String;";
        int[] empty = new int[0];
        assertSame(empty, SoftLink1201Runtime.fieldGetL(a, ref, empty), "the loader's fallback before any write");
        SoftLink1201Runtime.fieldSetL(a, "hi", ref);
        assertEquals("hi", SoftLink1201Runtime.fieldGetL(a, ref, null));
        SoftLink1201Runtime.fieldSetL(a, null, ref);
        assertNull(SoftLink1201Runtime.fieldGetL(a, ref, "fallback"), "a null the mod wrote stays null");
        assertArrayEquals(new int[0], (int[]) SoftLink1201Runtime.fieldGetL(b, ref, new int[0]));
    }
}
