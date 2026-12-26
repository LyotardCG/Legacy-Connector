package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which generation statuses count as a loaded chunk for a legacy generator ({@link RegionChunks#hasTerrain}). */
class RegionChunksTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test void aChunkIsLoadedOnceItsTerrainStands() {
        for (ChunkStatus s : List.of(ChunkStatus.EMPTY, ChunkStatus.STRUCTURE_STARTS, ChunkStatus.STRUCTURE_REFERENCES, ChunkStatus.BIOMES, ChunkStatus.NOISE, ChunkStatus.SURFACE)) {
            assertFalse(RegionChunks.terrainDone(s), s.toString());
        }
        for (ChunkStatus s : List.of(ChunkStatus.CARVERS, ChunkStatus.FEATURES, ChunkStatus.SPAWN, ChunkStatus.FULL)) assertTrue(RegionChunks.terrainDone(s), s.toString());
        assertFalse(RegionChunks.terrainDone(null));
    }

    /** 1.12 guaranteed a populating generator the 2x2 chunks at and beside its own; the features step guarantees the 3x3 around it, nothing further. */
    @Test void theFeaturesStepGuaranteesOnlyTheDirectNeighbours() {
        var dependencies = ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES).directDependencies();
        assertTrue(RegionChunks.terrainDone(dependencies.get(1)));
        for (int distance = 2; distance < dependencies.size(); distance++) assertFalse(RegionChunks.terrainDone(dependencies.get(distance)), "distance " + distance);
    }

    /** What a 1.7.10 generator hears about a chunk: it exists beside the populated one, whose neighbours have their terrain, and not in the predicted land beyond. */
    @Test void aPopulatingGeneratorFindsOnlyTheChunksBesideIt() {
        var dependencies = ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES).directDependencies();
        for (int distance = 0; distance < dependencies.size(); distance++) {
            assertEquals(distance == 0 || RegionChunks.terrainDone(dependencies.get(distance)), RegionChunks.madeForPopulation(distance), "distance " + distance);
        }
        assertFalse(RegionChunks.madeForPopulation(dependencies.size()));
    }

    @Test void noLevelHasNoTerrain() {
        assertFalse(RegionChunks.hasTerrain(null, 0, 0));
    }

    /** The 2x2 chunks 1.12 needed before it populated one: that chunk and its neighbours in +x and +z. */
    @Test void theFourChunksOfAPopulationAreLoaded() {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            boolean expected = (dx == 0 || dx == 1) && (dz == 0 || dz == 1);
            org.junit.jupiter.api.Assertions.assertEquals(expected, RegionChunks.populatedTogether(dx, dz), dx + "," + dz);
        }
    }

    /** A player in the middle of chunk 0,0: 1.12 made the chunks nearest to them first. */
    @Test void chunksNearerToThePlayerWereMadeBefore() {
        // chunk 5,0 is populated once 6,1 stands
        assertTrue(RegionChunks.madeBefore(8, 8, 10, 5, 0, 4, 0));
        assertTrue(RegionChunks.madeBefore(8, 8, 10, 5, 0, 6, 1));
        assertFalse(RegionChunks.madeBefore(8, 8, 10, 5, 0, 7, 0));
        // on the other side of the player the chunk itself is the last of its four
        assertTrue(RegionChunks.madeBefore(8, 8, 10, -5, 0, -4, 1));
        assertFalse(RegionChunks.madeBefore(8, 8, 10, -5, 0, -6, 0));
    }

    @Test void chunksOutOfViewWereNotMade() {
        assertTrue(RegionChunks.madeBefore(8, 8, 4, 4, 4, 4, 0));
        assertFalse(RegionChunks.madeBefore(8, 8, 3, 4, 4, 4, 0));
    }

    @Test void equallyFarChunksWereMadeInTheOrderOfXThenZ() {
        // the last of the four of 2,2 is 3,3; -3,-3, -3,3 and 3,-3 are as far from the player and sort before it
        assertTrue(RegionChunks.madeBefore(8, 8, 10, 2, 2, -3, 3));
        assertTrue(RegionChunks.madeBefore(8, 8, 10, 2, 2, 3, -3));
        // the last of the four of -3,-3 is itself; -3,3 is as far away and sorts after it
        assertFalse(RegionChunks.madeBefore(8, 8, 10, -3, -3, -3, 3));
    }
}
