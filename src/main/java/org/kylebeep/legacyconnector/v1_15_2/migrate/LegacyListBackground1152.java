package org.kylebeep.legacyconnector.v1_15_2.migrate;

/** A list with its own {@code renderBackground()} (1.14, 1.15): the first thing the list's render called, before the dirt. */
public interface LegacyListBackground1152 {
    void renderBackground();
}
