package org.kylebeep.legacyconnector.v1_15_2.migrate;

/** A list with its own {@code renderHoleBackground} (1.14, 1.15): asked for the strip above the list and for the one below it. */
public interface LegacyListHoles1152 {
    void renderHoleBackground(int from, int to, int alphaFrom, int alphaTo);
}
