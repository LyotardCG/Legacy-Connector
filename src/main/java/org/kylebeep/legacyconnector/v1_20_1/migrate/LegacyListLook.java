package org.kylebeep.legacyconnector.v1_20_1.migrate;

/**
 * What a selection list of up to 1.20.1 could leave out, and the size it was built with; every list has it ({@code AbstractSelectionListLookLegacy1201Mixin}).
 */
public interface LegacyListLook {
    void legacyconnector$renderBackground(boolean render);

    void legacyconnector$renderTopAndBottom(boolean render);

    void legacyconnector$renderSelection(boolean render);

    /** {@code width} and {@code height} as the old constructor and {@code updateSize} took them: the screen's height, not the list's. */
    void legacyconnector$size(int width, int height);

    /** The width it was built with, else the one it has. */
    int legacyconnector$oldWidth();

    /** The height it was built with (the screen's), else the one it has. */
    int legacyconnector$oldHeight();

    /** Whether old code gave the list its size, so width and height are those of {@link #legacyconnector$size}. */
    boolean legacyconnector$hasOldSize();

    /** What the list looks like: one of {@link LegacyListDirt1201}'s versions, {@link LegacyListDirt1201#NONE} when no old mod made it. */
    int legacyconnector$look();

    /** The list is one of the game's own classes that the layer built for an old mod: drawn as in that mod's version ({@link LegacyListDirt1201#era(String)}). */
    void legacyconnector$era(int era);
}
