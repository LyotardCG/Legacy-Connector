package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** One block entity that cannot write its data must not end the server, unless it is the game's or a modern mod's own. */
class ChunkTagGuardTest {
    private static CompoundTag broken() {
        throw new IllegalStateException("no item set");
    }

    @Test
    void translatedFailureSendsNoData() {
        assertTrue(ChunkTagGuard.orElse(this, ChunkTagGuardTest::broken, new CompoundTag(), c -> true).isEmpty());
        assertTrue(ChunkTagGuard.orElse(this, ChunkTagGuardTest::broken, new CompoundTag(), c -> true).isEmpty());
    }

    @Test
    void othersFailAsBefore() {
        assertThrows(IllegalStateException.class, () -> ChunkTagGuard.orElse(this, ChunkTagGuardTest::broken, new CompoundTag(), c -> false));
    }

    @Test
    void workingTagIsPassedOn() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", 1);
        assertSame(tag, ChunkTagGuard.orElse(this, () -> tag, null, c -> true));
    }
}
