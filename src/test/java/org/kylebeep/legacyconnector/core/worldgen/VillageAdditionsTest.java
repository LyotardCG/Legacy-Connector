package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Which building takes a place in a village, and how much of the land around it is kept out of the water. */
class VillageAdditionsTest {
    private static final ChunkPos START = new ChunkPos(3, -2);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** Builds with every {@code oneIn}-th seed only (0: never), and may follow the village's paths. */
    private record House(String name, int oneIn, List<BoundingBox> paths, VillageBuildingMemory memory) implements LegacyVillageSource.Building {
        House(String name, int oneIn) {
            this(name, oneIn, List.of(), null);
        }

        @Override
        public LegacyVillageSource.Weight weigh(Random rand) {
            return null;
        }

        @Override
        public BoundingBox footprint(int mode) {
            return oneIn != 0 && Math.floorMod(memory.seed(), oneIn) == 0 && mode == 3 ? new BoundingBox(0, 0, 0, 8, 5, 8) : null;
        }

        @Override
        public LegacyVillageSource.Building with(VillageBuildingMemory memory) {
            return new House(name, oneIn, paths, memory);
        }

        @Override
        public List<BoundingBox> pathsItFollows(List<BoundingBox> streets, List<BoundingBox> others) {
            return paths;
        }

        @Override
        public StructurePoolElement inVillage(List<BoundingBox> streets, List<BoundingBox> others) {
            return null;
        }
    }

    private static VillageAdditions.Candidate candidate(House house, int weight, int limit) {
        return new VillageAdditions.Candidate(house, weight, limit);
    }

    @Test
    void aBuildingThatIsMadeKeepsTheSeedOfItsPlace() {
        var tower = candidate(new House("tower", 1), 10, 1);
        for (int n = 0; n < 5; n++) {
            var chosen = VillageAdditions.choose(List.of(tower), Map.of(), new Random(n), 7, START, n);
            assertEquals(tower, chosen.candidate());
            assertEquals(VillageAdditions.seedOf(7, START, n), ((House) chosen.building()).memory().seed());
        }
    }

    @Test
    void theNextInTheListTakesThePlaceOfOneThatBuildsNothing() {
        var before = candidate(new House("before", 1), 1, 9);
        var nothing = candidate(new House("nothing", 0), 1_000_000, 1);
        var full = candidate(new House("full", 1), 1, 1);
        var after = candidate(new House("after", 1), 1, 1);
        var chosen = VillageAdditions.choose(List.of(before, nothing, full, after), Map.of(full, 1), new Random(1), 7, START, 0);
        assertEquals(after, chosen.candidate());
    }

    /** One seed in twenty builds: with other seeds on the later rolls it stands more often than its first seed alone allows. */
    @Test
    void theSameHandlerGetsAnotherSeedOnTheNextRoll() {
        var rare = candidate(new House("rare", 20), 1_000_000, 1);
        int built = 0, first = 0;
        for (int n = 0; n < 2000; n++) {
            if (VillageAdditions.choose(List.of(rare), Map.of(), new Random(n), 7, START, n) != null) built++;
            if (Math.floorMod(VillageAdditions.seedOf(7, START, n), 20) == 0) first++;
        }
        assertTrue(first > 60 && first < 140, "one in twenty: " + first);
        assertTrue(built > 380 && built < 530, "five rolls, 1 - 0.95^5 of 2000 = 452: " + built);
    }

    /** The old list held the game's own houses (weight 91): most of the later rolls fall on them, and the place is theirs. */
    @Test
    void aLaterRollMayFallOnTheVillagesOwnHouses() {
        var light = candidate(new House("light", 2), 9, 1);
        int built = 0;
        for (int n = 0; n < 2000; n++) if (VillageAdditions.choose(List.of(light), Map.of(), new Random(n), 7, START, n) != null) built++;
        assertTrue(built > 970 && built < 1130, "half, and nine in a hundred of the other half's rolls: " + built);
    }

    @Test
    void nothingIsBuiltWhenNoHandlerBuilds() {
        var nothing = candidate(new House("nothing", 0), 1_000_000, 1);
        assertNull(VillageAdditions.choose(List.of(nothing), Map.of(), new Random(1), 7, START, 0));
        assertNull(VillageAdditions.choose(List.of(nothing), new HashMap<>(Map.of(nothing, 1)), new Random(1), 7, START, 0));
    }

    private static boolean land(List<BoundingBox> area, int x, int z) {
        for (BoundingBox b : area) if (x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ()) return true;
        return false;
    }

    @Test
    void theLandReachesAsFarAsAWallAlongThePaths() {
        BoundingBox street = new BoundingBox(0, 64, 0, 30, 64, 2), plot = new BoundingBox(4, 64, 3, 5, 66, 4), row = new BoundingBox(10, 64, 22, 18, 64, 22);
        for (boolean wall : new boolean[] {false, true}) {
            var post = new House("post", 1, wall ? List.of(street, row) : List.of(), null);
            var area = VillageAdditions.area(List.of(street), List.of(), List.of(plot), new ArrayList<>(List.of(new VillageAdditions.Plot(post, BlockPos.ZERO, 0, plot))));
            assertTrue(land(area, 10, -11));
            assertFalse(land(area, 10, -22));
            assertEquals(wall, land(area, 10, -21), "beside the street");
            assertEquals(wall, land(area, 14, 43), "behind a deep building");
            assertFalse(land(area, 42, 1), "beyond the end of the street");
        }
    }

    static class Wall1710 extends legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureVillagePieces.Village {
        legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureVillagePieces.Start start;

        @Override
        public boolean addComponentParts(legacyconnector.v1_7_10.net.minecraft.world.World world, Random rand,
                legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureBoundingBox box) {
            return true;
        }
    }

    static class HighWall1710 extends Wall1710 {}

    static class Wall1122 extends legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureVillagePieces.Village {
        legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureVillagePieces.Start start;

        @Override
        public boolean addComponentParts(legacyconnector.v1_12_2.net.minecraft.world.World world, Random rand,
                legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureBoundingBox box) {
            return true;
        }
    }

    @Test
    void onlyAComponentThatKeepsTheStartFollowsThePaths() {
        var start7 = legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureVillagePieces.Start.class;
        var start12 = legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureVillagePieces.Start.class;
        assertTrue(VillageAdditions.keepsVillage(Wall1710.class, start7));
        assertTrue(VillageAdditions.keepsVillage(HighWall1710.class, start7));
        assertTrue(VillageAdditions.keepsVillage(Wall1122.class, start12));
        assertFalse(VillageAdditions.keepsVillage(testmod1710.VillageHouse1710.class, start7));
        assertFalse(VillageAdditions.keepsVillage(null, start7));
    }
}
