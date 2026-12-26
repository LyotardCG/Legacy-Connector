package org.kylebeep.legacyconnector.v1_13_2.migrate;

/** 1.13's {@code BlockFaceShape}: what a side of a block offers to torches, fences and panes. 1.14 reads that from the block's support shape ({@link Blocks1132}). */
public enum BlockFaceShape1132 {
    SOLID,
    BOWL,
    CENTER_SMALL,
    MIDDLE_POLE_THIN,
    CENTER,
    MIDDLE_POLE,
    CENTER_BIG,
    MIDDLE_POLE_THICK,
    UNDEFINED
}
