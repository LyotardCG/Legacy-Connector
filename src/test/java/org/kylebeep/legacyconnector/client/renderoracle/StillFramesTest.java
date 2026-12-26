package org.kylebeep.legacyconnector.client.renderoracle;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When two settings count as drawing the same picture. */
class StillFramesTest {
    private static int[] picture(int moved) {
        int[] p = new int[64];
        for (int i = 0; i < p.length; i++) p[i] = 0xFF000000 | i * 3;
        for (int i = 0; i < moved; i++) p[i] += 5;
        return p;
    }

    private static String verdict(int off0, int on0, int off1, int on1, int off2) {
        return StillFrames.verdict(new int[][] {picture(off0), picture(off1), picture(off2)}, new int[][] {picture(on0), picture(on1)});
    }

    @Test
    void aStillViewHasToBeExactlyTheSame() {
        assertTrue(verdict(0, 0, 0, 0, 0).startsWith("PICTURE same: off to on 0 pixels"));
        assertTrue(verdict(0, 1, 0, 1, 0).startsWith("PICTURE differs: off to on 1 pixels by at most 5, same setting 0 pixels"));
    }

    @Test
    void whatMovesAnywayDoesNotCount() {
        assertTrue(verdict(0, 1, 2, 3, 4).startsWith("PICTURE same"));
        assertTrue(verdict(0, 9, 2, 9, 4).startsWith("PICTURE differs"));
    }

    @Test
    void anEmptyPictureProvesNothing() {
        int[] black = new int[64];
        assertTrue(StillFrames.verdict(new int[][] {black, black, black}, new int[][] {black, black}).startsWith("PICTURE empty"));
    }

    @Test
    void alphaIsNotSeen() {
        assertArrayEquals(new long[] {1, 2}, StillFrames.difference(new int[] {0xFF000001, 0x00000005}, new int[] {0x7F000001, 0x00000007}));
    }
}
