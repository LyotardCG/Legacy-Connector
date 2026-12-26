package org.kylebeep.legacyconnector.core.worldgen;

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

    /** An island far above the ground, larger than the generation region: its veins got a copy from every pass, hanging in the air below it. */
    @Test
    void aVeinPastTheRegionIsKeptByOnePass() {
        int passes = OreSpread.deepPasses(-64);
        for (int i = 0; i < 300; i++) {
            int x = i * 37, y = 5 + i % 200, z = i * 53, kept = 0;
            for (int k = -1; k < passes; k++) {
                int shift = k < 0 ? 0 : OreSpread.bottomOfPass(-64, k);
                OreSpread.reset();
                boolean first = !OreSpread.farOreOfOtherPass(x, y, z, shift, -64);
                for (int d = 1; d < 5; d++) assertEquals(first, !OreSpread.farOreOfOtherPass(x + d, y + d / 2, z, shift, -64), "whole veins");
                if (first) kept++;
                if (y >= OreSpread.PIVOT) assertEquals(shift == 0, first, "at its own height from sea level up");
            }
            assertEquals(1, kept, "vein at y " + y);
        }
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

    /** A vein of a hundred blocks, written in one go: spread it lands at several heights in pieces, moved as one piece only the bottom pass keeps it. */
    @Test
    void aLongVeinOfAnUnspreadModMovesAsOnePiece() {
        java.util.Set<Integer> spread = new java.util.HashSet<>(), whole = new java.util.HashSet<>();
        for (int i = 0; i < 100; i++) spread.add(OreSpread.veinPass(i, 30 + i / 4, 5, OreSpread.deepPasses(-64)));
        assertTrue(spread.size() > 1, "ten blocks from its first write a new piece begins");
        OreSpread.running(true, () -> {
            OreSpread.reset();
            assertEquals(1, OreSpread.deepPasses(-64), "one deep pass, at the world bottom");
            assertEquals(1, OreSpread.passIndex(-64, -64, 1));
            for (int i = 0; i < 100; i++) whole.add(OreSpread.veinPass(i, 30 + i / 4, 5, 1));
            whole.add(OreSpread.veinPass(0, 200, 0, 1)); // also what lies above sea level
        });
        assertEquals(java.util.Set.of(1), whole);
        assertEquals(1, OreSpread.featureCount(true));
        assertEquals(4, OreSpread.deepPasses(-64), "the next generator is spread again");
        assertEquals(4, OreSpread.featureCount(false));
    }

    @Test
    void onlyAModOfConfiguredVeinsMovesAsOnePieceByDefault() {
        assertTrue(org.kylebeep.legacyconnector.core.LegacyConfig.deepUnspread("CustomOreGen", "x.Y"));
        assertTrue(org.kylebeep.legacyconnector.core.LegacyConfig.deepUnspread("customoregen", "x.Y"), "a generator's namespace");
        assertFalse(org.kylebeep.legacyconnector.core.LegacyConfig.deepUnspread("thermalfoundation", "x.Y"));
        assertFalse(org.kylebeep.legacyconnector.core.LegacyConfig.deepUnspread(null, "x.Y"));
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
