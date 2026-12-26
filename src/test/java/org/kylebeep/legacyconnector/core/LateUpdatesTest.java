package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** The rules of 1.7.10's and 1.12.2's {@code WorldServer.scheduleBlockUpdate} and {@code tickUpdates} (read from their bytecode). */
class LateUpdatesTest {
    private static final BlockPos AT = new BlockPos(0, 64, 0);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void waitsItsTimeOnceForEachPlaceAndRunsOnlyWhileTheBlockStands() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of(AT, Blocks.WHEAT.defaultBlockState())).withWorldData();
        long now = level.getGameTime();
        List<String> ran = new ArrayList<>();
        LateUpdates.add(level, AT, Blocks.WHEAT, 100, () -> ran.add("first"));
        LateUpdates.add(level, AT, Blocks.WHEAT, 5, () -> ran.add("second"));
        assertTrue(LateUpdates.waits(level, AT, Blocks.WHEAT));
        assertFalse(LateUpdates.waits(level, AT.above(), Blocks.WHEAT));
        LateUpdates.run(level, now + 99);
        assertEquals(List.of(), ran, "neither before its time nor a second one beside it");
        LateUpdates.run(level, now + 100);
        assertEquals(List.of("first"), ran);
        assertFalse(LateUpdates.waits(level, AT, Blocks.WHEAT));

        LateUpdates.add(level, AT, Blocks.WHEAT, 1, () -> ran.add("gone"));
        level.put(AT, Blocks.STONE.defaultBlockState());
        LateUpdates.run(level, now + 200);
        assertEquals(List.of("first"), ran, "another block stands there");
    }

    /** What waits holds its level, so none of it may outlive the level. */
    @Test
    void aClosedLevelLeavesNothingWaiting() throws ReflectiveOperationException {
        var closed = BlocksLevel.of(Map.of(AT, Blocks.WHEAT.defaultBlockState())).withWorldData();
        var open = BlocksLevel.of(Map.of(AT, Blocks.WHEAT.defaultBlockState())).withWorldData();
        LateUpdates.add(closed, AT, Blocks.WHEAT, 5, () -> {});
        LateUpdates.add(open, AT, Blocks.WHEAT, 5, () -> {});
        LateUpdates.forget(closed);
        assertFalse(LateUpdates.waits(closed, AT, Blocks.WHEAT));
        assertTrue(LateUpdates.waits(open, AT, Blocks.WHEAT));
        LateUpdates.forget(null);
        assertFalse(LateUpdates.waits(open, AT, Blocks.WHEAT));
    }
}
