package org.kylepitcock.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OreSpreadTest {
    @BeforeEach
    void fresh() {
        OreSpread.reset();
    }

    @Test
    void stepsAreEvenlySpacedBetweenZeroAndTheFloor() {
        assertEquals(64, OreSpread.stepFor(2));
        assertEquals(32, OreSpread.stepFor(3));
        assertEquals(16, OreSpread.stepFor(5));
        assertEquals(4, OreSpread.deepPasses(-64, 5));
        assertEquals(2, OreSpread.deepPasses(-64, 3));
        assertEquals(1, OreSpread.deepPasses(-64, 2));
        assertEquals(2, OreSpread.deepPasses(-32, 5), "a dimension with a higher floor gets only the passes below 0");
        assertEquals(0, OreSpread.deepPasses(0, 5), "no deep pass in the Nether or the End");
    }

    @Test
    void veinsStartingAtOrAboveSeaLevelStayWhereTheyAre() {
        for (int i = 0; i < 200; i++) assertEquals(0, OreSpread.decide(i * 7, 64 + i % 80, i * 3, 4));
    }

    @Test
    void lowVeinsSpreadEvenlyOverAllPasses() {
        for (int passes : new int[] {1, 2, 4}) {
            int[] n = new int[passes + 1];
            int total = 20000;
            for (int i = 0; i < total; i++) n[OreSpread.decide(i * 5 - 900, i % 64, i * 11, passes)]++;
            for (int c : n) assertTrue(c > total / (passes + 1) * 0.9 && c < total / (passes + 1) * 1.1, passes + " passes: " + java.util.Arrays.toString(n));
        }
    }

    @Test
    void everyLegacyLayerBelow64ReachesEveryPass() {
        boolean[][] seen = new boolean[64][5];
        for (int i = 0; i < 40000; i++) seen[i % 64][OreSpread.decide(i, i % 64, i * 31, 4)] = true;
        for (int y = 0; y < 64; y++) for (int p = 0; p < 5; p++) assertTrue(seen[y][p], "layer " + y + " pass " + p);
    }

    @Test
    void copiesOfARangeOverlapIntoOneBand() {
        // copper 40-75: with 5 passes (step 16) the copies' ranges [40-s, 75-s] for s = 0,16,32,48,64 leave no height from -24 to 75 uncovered
        int lo = 40, hi = 75, step = OreSpread.stepFor(5);
        boolean[] covered = new boolean[200];
        for (int p = 0; p <= 4; p++) for (int y = lo - p * step; y <= hi - p * step; y++) covered[y + 64] = true;
        for (int y = lo - 64; y <= hi; y++) assertTrue(covered[y + 64], "modern y " + y);
        // with 2 passes there is a hole
        step = OreSpread.stepFor(2);
        boolean hole = false;
        boolean[] c2 = new boolean[200];
        for (int p = 0; p <= 1; p++) for (int y = lo - p * step; y <= hi - p * step; y++) c2[y + 64] = true;
        for (int y = lo - 64; y <= hi; y++) hole |= !c2[y + 64];
        assertTrue(hole);
    }

    @Test
    void passIndexFollowsTheShift() {
        assertEquals(0, OreSpread.passIndex(0, -64, 4, 16));
        assertEquals(4, OreSpread.passIndex(-64, -64, 4, 16), "the bottom pass has the highest index");
        assertEquals(3, OreSpread.passIndex(-48, -64, 4, 16));
        assertEquals(1, OreSpread.passIndex(-16, -64, 4, 16));
    }

    @Test
    void aVeinMovesAsAWholeAndDecidesByItsFirstBlock() {
        for (int seed = 0; seed < 50; seed++) {
            OreSpread.reset();
            int x = seed * 17, z = seed * 29;
            int first = OreSpread.veinPass(x, 30, z, 4);
            assertEquals(first, OreSpread.veinPass(x + 5, 35, z - 4, 4));
            assertEquals(first, OreSpread.veinPass(x + 3, 24, z + 8, 4));
        }
    }

    @Test
    void aVeinStartingHighIsNaturalWholeEvenWhereItReachesDown() {
        OreSpread.reset();
        assertEquals(0, OreSpread.veinPass(100, 70, 100, 4));
        assertEquals(0, OreSpread.veinPass(103, 62, 98, 4), "its lower part follows the origin");
    }

    @Test
    void exactlyOnePassKeepsAnOreAndOnlyTheNormalPassKeepsTheRest() {
        int passes = 4;
        for (int vein = 0; vein <= passes; vein++) {
            int kept = 0;
            for (int pass = 0; pass <= passes; pass++) if (!OreSpread.refuse(true, false, pass, pass == passes, vein)) kept++;
            assertEquals(1, kept);
        }
        for (int pass = 0; pass <= passes; pass++) {
            assertEquals(pass != 0, OreSpread.refuse(false, false, pass, pass == passes, 0));
            assertEquals(pass != passes, OreSpread.refuse(true, true, pass, pass == passes, 0), "the bedrock floor is the bottom pass's");
        }
        assertFalse(OreSpread.refuse(true, false, 0, false, 0));
    }
}
