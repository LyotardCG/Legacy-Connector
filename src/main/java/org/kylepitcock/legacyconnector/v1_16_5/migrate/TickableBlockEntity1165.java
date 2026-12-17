package org.kylepitcock.legacyconnector.v1_16_5.migrate;

/**
 * Minecraft 1.16.5's {@code TickableBlockEntity} (MCP {@code ITickableTileEntity}), which 1.17 removed in favour of block-supplied tickers. Forward stage
 * A1 renames the interface to this one (forward/1.16.5/mc-classes.tsv); the layer ticks such a block entity when its block supplies no ticker
 * ({@link BlockEntity1165#TICKER}).
 */
public interface TickableBlockEntity1165 {
    void tick();
}
