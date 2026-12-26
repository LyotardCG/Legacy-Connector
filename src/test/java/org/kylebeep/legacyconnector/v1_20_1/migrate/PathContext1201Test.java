package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import org.junit.jupiter.api.Test;

/** A bridged {@code isPathfindable(state, level, pos, type)} override gets the pathfinder's level and position, or an empty level at the origin: never null. */
class PathContext1201Test {
    @Test
    void outsideAPathTypeCheckTheOverrideGetsAnEmptyLevelAtTheOrigin() {
        assertSame(EmptyBlockGetter.INSTANCE, PathContext1201.level(null));
        assertEquals(BlockPos.ZERO, PathContext1201.pos(null));
    }

    @Test
    void insideAPathTypeCheckTheOverrideGetsItsLevelAndAnImmutablePosition() {
        BlockGetter level = EmptyBlockGetter.INSTANCE;
        BlockPos.MutableBlockPos moving = new BlockPos.MutableBlockPos(4, 83, -157);
        PathContext1201.Frame frame = PathContext1201.frame();
        BlockGetter oldLevel = PathContext1201.swapLevel(frame, level);
        BlockPos oldPos = PathContext1201.swapPos(frame, moving);
        try {
            assertSame(level, PathContext1201.level(null));
            BlockPos given = PathContext1201.pos(null);
            assertEquals(new BlockPos(4, 83, -157), given);
            assertNotSame(moving, given, "the pathfinder moves its mutable position; the override keeps what it was given");
            // a nested check restores the outer one
            BlockPos outer = PathContext1201.swapPos(frame, BlockPos.ZERO.above());
            assertEquals(BlockPos.ZERO.above(), PathContext1201.pos(null));
            PathContext1201.swapPos(frame, outer);
            assertEquals(new BlockPos(4, 83, -157), PathContext1201.pos(null));
        } finally {
            PathContext1201.swapLevel(frame, oldLevel);
            PathContext1201.swapPos(frame, oldPos);
        }
        assertEquals(BlockPos.ZERO, PathContext1201.pos(null));
    }

    /** A shape that is not the state's alone (a shulker box's) is asked at the place, for an old mod and during a check only. */
    @org.junit.jupiter.api.Test
    void theDefaultAsksThePlaceOfAnOldModsChangingShape() {
        org.kylebeep.legacyconnector.GameForTests.boot();
        var box = net.minecraft.world.level.block.Blocks.SHULKER_BOX.defaultBlockState();
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        org.junit.jupiter.api.Assertions.assertFalse(PathContext1201.asksThePlace(box, "1.20.1"));
        PathContext1201.Frame frame = PathContext1201.frame();
        var before = PathContext1201.swapLevel(frame, net.minecraft.world.level.EmptyBlockGetter.INSTANCE);
        try {
            org.junit.jupiter.api.Assertions.assertTrue(PathContext1201.asksThePlace(box, "1.20.1"));
            org.junit.jupiter.api.Assertions.assertTrue(PathContext1201.asksThePlace(box, "1.16.5"));
            org.junit.jupiter.api.Assertions.assertFalse(PathContext1201.asksThePlace(box, ""));
            org.junit.jupiter.api.Assertions.assertFalse(PathContext1201.asksThePlace(stone, "1.20.1"));
            org.junit.jupiter.api.Assertions.assertFalse(PathContext1201.asksThePlace(box));
        } finally {
            PathContext1201.swapLevel(frame, before);
        }
    }
}
