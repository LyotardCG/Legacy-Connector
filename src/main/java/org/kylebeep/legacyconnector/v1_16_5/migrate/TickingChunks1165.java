package org.kylebeep.legacyconnector.v1_16_5.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime;

/**
 * {@code ServerChunkCache.isTickingChunk(BlockPos)} up to 1.16.5: the server asked it before each block entity tick, block event and scheduled block or
 * fluid tick, and a mod answered false to hold a block still. The layer puts the method back ({@code ServerChunkCacheTickingLegacy1165Mixin}, an {@code E}
 * row of {@code mixin-targets.tsv}) and asks it at those places ({@code LevelTickingBlocks1165Mixin}, {@code ServerLevelScheduledTicks1165Mixin}), only
 * when a mod of those versions is loaded.
 */
public final class TickingChunks1165 {
    /** The method the layer's mixin puts on {@code ServerChunkCache}. */
    public interface Source {
        boolean isTickingChunk(BlockPos pos);
    }

    /** Whether a mod of 1.16.5 or older is loaded; decided once, the mod list does not change. */
    private static final class Asked {
        static final boolean YES = any();

        private static boolean any() {
            for (String id : Forge1201Runtime.modIds()) if (Forge1201Runtime.upTo1165(id)) return true;
            return false;
        }
    }

    private TickingChunks1165() {}

    /** Whether the block at {@code pos} ticks, as the mods' answers leave it. */
    public static boolean ticks(ServerLevel level, BlockPos pos) {
        return !Asked.YES || !((Object) level.getChunkSource() instanceof Source source) || source.isTickingChunk(pos);
    }
}
