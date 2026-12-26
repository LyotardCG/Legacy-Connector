package org.kylebeep.legacyconnector.core;

/**
 * Reads of mods' tables by a block's or item's number (the loader's NumberTableReads calls these): a number from {@code limit} up, which the old game did
 * not have, and which the table has no place for, reads as an empty place. Any other index throws what the array throws.
 */
public final class NumberTables {
    private NumberTables() {}

    private static boolean beyond(int length, int number, int limit) {
        return number >= limit && number >= length;
    }

    /** An element of a {@code byte[]} or {@code boolean[]}, which one instruction reads. */
    public static int byteAt(Object table, int number, int limit) {
        if (table instanceof boolean[] flags) return !beyond(flags.length, number, limit) && flags[number] ? 1 : 0;
        byte[] bytes = (byte[]) table;
        return beyond(bytes.length, number, limit) ? 0 : bytes[number];
    }

    public static char at(char[] table, int number, int limit) {
        return beyond(table.length, number, limit) ? (char) 0 : table[number];
    }

    public static short at(short[] table, int number, int limit) {
        return beyond(table.length, number, limit) ? 0 : table[number];
    }

    public static int at(int[] table, int number, int limit) {
        return beyond(table.length, number, limit) ? 0 : table[number];
    }

    public static long at(long[] table, int number, int limit) {
        return beyond(table.length, number, limit) ? 0 : table[number];
    }

    public static float at(float[] table, int number, int limit) {
        return beyond(table.length, number, limit) ? 0 : table[number];
    }

    public static double at(double[] table, int number, int limit) {
        return beyond(table.length, number, limit) ? 0 : table[number];
    }

    public static Object at(Object[] table, int number, int limit) {
        return beyond(table.length, number, limit) ? null : table[number];
    }
}
