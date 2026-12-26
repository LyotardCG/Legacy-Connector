package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class NumberTablesTest {
    @Test
    void aNumberTheOldGameDidNotHaveIsAnEmptyPlace() {
        byte[] table = new byte[4096];
        table[4095] = 7;
        assertEquals(7, NumberTables.byteAt(table, 4095, 4096));
        assertEquals(0, NumberTables.byteAt(table, 25000, 4096));
        boolean[] flags = new boolean[4096];
        flags[5] = true;
        assertEquals(1, NumberTables.byteAt(flags, 5, 4096));
        assertEquals(0, NumberTables.byteAt(flags, 25000, 4096));
        assertNull(NumberTables.at(new Object[4096], 25000, 4096));
        assertEquals(0, NumberTables.at(new int[4096], 4096, 4096));
    }

    @Test
    void whatThrewBeforeStillDoes() {
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> NumberTables.at(new int[256], 300, 4096));
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> NumberTables.byteAt(new byte[4096], -1, 4096));
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> NumberTables.at(new Object[4096], 5000, 32000));
        assertThrows(NullPointerException.class, () -> NumberTables.byteAt(null, 1, 4096));
    }
}
