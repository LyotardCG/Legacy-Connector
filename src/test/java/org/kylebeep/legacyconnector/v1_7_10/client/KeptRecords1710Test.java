package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.util.ChunkCoordinates;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** The record a mod keeps in {@code RenderGlobal.mapSoundPositions} belongs to the jukebox at its place. */
class KeptRecords1710Test {
    @Test
    void onlyTheRecordOfThatJukeboxEnds() {
        Object here = new Object(), there = new Object();
        Map<Object, Object> playing = new HashMap<>(Map.of(new ChunkCoordinates(1, 64, -3), here, new ChunkCoordinates(9, 64, -3), there));
        assertNull(KeptRecords1710.take(playing, new BlockPos(2, 64, -3)));
        assertSame(here, KeptRecords1710.take(playing, new BlockPos(1, 64, -3)));
        assertEquals(1, playing.size());
        assertNull(KeptRecords1710.take(playing, new BlockPos(1, 64, -3)), "it is gone");
        assertNull(KeptRecords1710.take(null, BlockPos.ZERO));
    }
}
