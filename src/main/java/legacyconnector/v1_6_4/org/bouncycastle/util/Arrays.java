package legacyconnector.v1_6_4.org.bouncycastle.util;

import java.math.BigInteger;

/**
 * BouncyCastle's {@code Arrays}. Minecraft up to 1.6.4 came with that library (version 1.47 with 1.6.4) and 1.7 dropped it, so mods of those versions use
 * the class without bringing it along. Same results as the library's, null included.
 */
public final class Arrays {
    private Arrays() {}

    public static boolean areEqual(boolean[] a, boolean[] b) {
        return java.util.Arrays.equals(a, b);
    }

    public static boolean areEqual(char[] a, char[] b) {
        return java.util.Arrays.equals(a, b);
    }

    public static boolean areEqual(byte[] a, byte[] b) {
        return java.util.Arrays.equals(a, b);
    }

    public static boolean areEqual(int[] a, int[] b) {
        return java.util.Arrays.equals(a, b);
    }

    public static boolean areEqual(long[] a, long[] b) {
        return java.util.Arrays.equals(a, b);
    }

    public static boolean areEqual(BigInteger[] a, BigInteger[] b) {
        return java.util.Arrays.equals(a, b);
    }

    public static boolean constantTimeAreEqual(byte[] a, byte[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        int differ = 0;
        for (int i = 0; i != a.length; i++) differ |= a[i] ^ b[i];
        return differ == 0;
    }

    public static void fill(byte[] array, byte value) {
        java.util.Arrays.fill(array, value);
    }

    public static void fill(long[] array, long value) {
        java.util.Arrays.fill(array, value);
    }

    public static void fill(short[] array, short value) {
        java.util.Arrays.fill(array, value);
    }

    public static void fill(int[] array, int value) {
        java.util.Arrays.fill(array, value);
    }

    public static int hashCode(byte[] data) {
        if (data == null) return 0;
        int hash = data.length + 1;
        for (int i = data.length - 1; i >= 0; i--) hash = hash * 257 ^ data[i];
        return hash;
    }

    public static int hashCode(char[] data) {
        if (data == null) return 0;
        int hash = data.length + 1;
        for (int i = data.length - 1; i >= 0; i--) hash = hash * 257 ^ data[i];
        return hash;
    }

    public static int hashCode(int[] data) {
        if (data == null) return 0;
        int hash = data.length + 1;
        for (int i = data.length - 1; i >= 0; i--) hash = hash * 257 ^ data[i];
        return hash;
    }

    public static int hashCode(BigInteger[] data) {
        if (data == null) return 0;
        int hash = data.length + 1;
        for (int i = data.length - 1; i >= 0; i--) hash = hash * 257 ^ data[i].hashCode();
        return hash;
    }

    public static byte[] clone(byte[] data) {
        return data == null ? null : data.clone();
    }

    public static int[] clone(int[] data) {
        return data == null ? null : data.clone();
    }

    public static BigInteger[] clone(BigInteger[] data) {
        return data == null ? null : data.clone();
    }

    public static byte[] copyOf(byte[] data, int newLength) {
        return java.util.Arrays.copyOf(data, newLength);
    }

    public static int[] copyOf(int[] data, int newLength) {
        return java.util.Arrays.copyOf(data, newLength);
    }

    public static long[] copyOf(long[] data, int newLength) {
        return java.util.Arrays.copyOf(data, newLength);
    }

    public static BigInteger[] copyOf(BigInteger[] data, int newLength) {
        return java.util.Arrays.copyOf(data, newLength);
    }

    public static byte[] copyOfRange(byte[] data, int from, int to) {
        return java.util.Arrays.copyOfRange(data, from, to);
    }

    public static int[] copyOfRange(int[] data, int from, int to) {
        return java.util.Arrays.copyOfRange(data, from, to);
    }

    public static long[] copyOfRange(long[] data, int from, int to) {
        return java.util.Arrays.copyOfRange(data, from, to);
    }

    public static BigInteger[] copyOfRange(BigInteger[] data, int from, int to) {
        return java.util.Arrays.copyOfRange(data, from, to);
    }
}
