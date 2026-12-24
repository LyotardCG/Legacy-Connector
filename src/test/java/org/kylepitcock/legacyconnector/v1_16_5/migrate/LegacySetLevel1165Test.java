package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

/**
 * The loop shape of {@link BlockEntity1165#legacySetLevel}: 1.21.1's setLevel runs a 1.16 mod's setLevelAndPosition override once; the override's super
 * call (redirected to {@link BlockEntity1165#setLevelAndPosition}, which calls setLevel) comes back into the hook and must fall through to vanilla instead
 * of running the override again.
 */
class LegacySetLevel1165Test {
    /** Stands in for a 1.16 tile: its override "calls super", i.e. reaches the setLevel hook again, as the real super call does. */
    static class Tile {
        int overrideRuns;
        int vanillaRuns;

        public void setLevelAndPosition(Level level, BlockPos pos) {
            overrideRuns++;
            setLevel(level); // super.setLevelAndPosition -> BlockEntity1165.setLevelAndPosition -> be.setLevel
        }

        /** What the mixin does at the head of BlockEntity.setLevel, then vanilla's body. */
        void setLevel(Level level) {
            if (BlockEntity1165.legacySetLevel(this, level, null)) return;
            vanillaRuns++;
        }
    }

    /** Inherits the override. */
    static class SubTile extends Tile {}

    /** A block entity with no legacy override. */
    static class Modern {}

    @Test
    void theOverrideRunsOnceAndItsSuperCallSetsTheLevel() {
        Tile tile = new Tile();
        tile.setLevel(null);
        assertEquals(1, tile.overrideRuns);
        assertEquals(1, tile.vanillaRuns);
        // a second binding (the chunk rebinding the block entity) runs it again: the guard is only held during the call
        tile.setLevel(null);
        assertEquals(2, tile.overrideRuns);
        assertEquals(2, tile.vanillaRuns);
    }

    @Test
    void anInheritedOverrideIsFound() {
        SubTile tile = new SubTile();
        tile.setLevel(null);
        assertEquals(1, tile.overrideRuns);
        assertEquals(1, tile.vanillaRuns);
    }

    @Test
    void otherBlockEntitiesAreLeftToVanilla() {
        assertFalse(BlockEntity1165.legacySetLevel(new Modern(), null, null));
    }

    @Test
    void theGuardIsPerInstance() {
        // one tile's override binding another tile (a multiblock master setting up its parts) runs the other's override too
        Tile other = new Tile();
        Tile master = new Tile() {
            @Override
            public void setLevelAndPosition(Level level, BlockPos pos) {
                other.setLevel(level);
                super.setLevelAndPosition(level, pos);
            }
        };
        assertTrue(BlockEntity1165.legacySetLevel(master, null, null));
        assertEquals(1, other.overrideRuns);
        assertEquals(1, other.vanillaRuns);
        assertEquals(1, master.overrideRuns);
        assertEquals(1, master.vanillaRuns);
    }
}
