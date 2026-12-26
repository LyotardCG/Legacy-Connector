package org.kylebeep.legacyconnector.v1_20_1.migrate;

/** The lookup of a compiler-made switch table for a class that was an enum when the mod was built (the loader's {@code FormerEnumSwitch1201}). */
public final class SwitchTables1201 {
    private SwitchTables1201() {}

    /** {@code table[index]}; 0, the compiler's "no case names it", for a value that is not in the table: the switch takes its default branch. */
    public static int at(int[] table, int index) {
        return index >= 0 && index < table.length ? table[index] : 0;
    }
}
