package org.kylebeep.legacyconnector.v1_7_10.bridge;

/** A modern block a 1.7.10 (or older) registry swap may put a mod's blocks behind ({@link VanillaSwap1710}); mixed into Block. */
public interface SwapTarget1710 {
    /** The swaps, or null for none (nearly every block). */
    VanillaSwap1710.BlockSwap[] legacyconnector$swaps1710();

    void legacyconnector$setSwaps1710(VanillaSwap1710.BlockSwap[] swaps);
}
