package org.kylebeep.legacyconnector.api.internal;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.api.LegacyBlocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Addons' replacements of what legacy code places ({@link LegacyBlocks#onLegacyPlace}); read by the 1.7.10 {@code World.setBlock} and the 1.12.2
 * {@code World.setBlockState}, each with the replacements made for its own family.
 */
public final class LegacyPlacements {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/AddonApi");
    private static final Map<Block, LegacyBlocks.Placement> BY_BLOCK = new ConcurrentHashMap<>();
    private static final Map<Block, LegacyBlocks.Placement> BY_BLOCK_1122 = new ConcurrentHashMap<>();

    private LegacyPlacements() {}

    public static void register(Block block, LegacyBlocks.Placement placement) {
        BY_BLOCK.put(block, placement);
    }

    public static void register1122(Block block, LegacyBlocks.Placement placement) {
        BY_BLOCK_1122.put(block, placement);
    }

    /** Whether 1.12.2 code's writes have to be asked about at all. */
    public static boolean any1122() {
        return !BY_BLOCK_1122.isEmpty();
    }

    /** The state 1.7.10 code really places at {@code pos}: {@code state} unless an addon replaced its block's placement; null places nothing. */
    public static BlockState placed(LevelAccessor level, BlockPos pos, BlockState state) {
        return placed(BY_BLOCK, level, pos, state);
    }

    /** {@link #placed} for 1.12.2 code. */
    public static BlockState placed1122(LevelAccessor level, BlockPos pos, BlockState state) {
        return placed(BY_BLOCK_1122, level, pos, state);
    }

    private static BlockState placed(Map<Block, LegacyBlocks.Placement> byBlock, LevelAccessor level, BlockPos pos, BlockState state) {
        if (state == null || byBlock.isEmpty()) return state;
        LegacyBlocks.Placement placement = byBlock.get(state.getBlock());
        if (placement == null) return state;
        try {
            return placement.place(level, pos, state);
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("An addon's placement of {} failed; the block is placed as it is: {}", state, e.toString());
            return state;
        }
    }
}
