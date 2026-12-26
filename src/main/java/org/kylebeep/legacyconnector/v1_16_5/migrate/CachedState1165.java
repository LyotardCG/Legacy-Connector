package org.kylebeep.legacyconnector.v1_16_5.migrate;

/**
 * A block entity with its own {@code clearCache()}: up to 1.16 the game called it when the block's state changed under the block entity, and mods drop there what they
 * worked out from the state (a cached direction). 1.17 hands the new state to {@code setBlockState} instead; {@code BlockEntityCache1165Mixin} calls the old
 * method after that. Put on such a class by forward/1.16.5/mc-bridges.tsv.
 */
public interface CachedState1165 {
    void clearCache();
}
