package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The order in which chunks are populated ahead of a chunk is the one the old game's chunk provider had. */
class PopulationOrderTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** The game played through: chunks made nearest first; each new one populates itself, -x, -z and -x-z where their 2x2 stands. */
    private static List<ChunkPos> original(double px, double pz, int view, java.util.Comparator<ChunkPos> order) {
        int cx = (int) Math.floor(px) >> 4, cz = (int) Math.floor(pz) >> 4;
        List<ChunkPos> made = new ArrayList<>();
        for (int x = cx - view; x <= cx + view; x++) for (int z = cz - view; z <= cz + view; z++) made.add(new ChunkPos(x, z));
        made.sort(order); // stable, as Collections.sort was
        Set<ChunkPos> there = new HashSet<>();
        List<ChunkPos> populated = new ArrayList<>();
        for (ChunkPos c : made) {
            there.add(c);
            for (int[] d : new int[][] {{0, 0}, {-1, 0}, {0, -1}, {-1, -1}}) {
                int x = c.x + d[0], z = c.z + d[1];
                ChunkPos p = new ChunkPos(x, z);
                if (!populated.contains(p) && there.contains(p) && there.contains(new ChunkPos(x + 1, z)) && there.contains(new ChunkPos(x, z + 1))
                        && there.contains(new ChunkPos(x + 1, z + 1))) populated.add(p);
            }
        }
        return populated;
    }

    private static double square(ChunkPos c, double px, double pz) {
        double dx = c.x * 16 + 8 - px, dz = c.z * 16 + 8 - pz;
        return dx * dx + dz * dz;
    }

    /** Forge 1.7.10's ChunkCoordComparator, copied from its bytecode. */
    private static int forge1710(ChunkPos a, ChunkPos b, int x, int z) {
        int ax = a.x - x, az = a.z - z, bx = b.x - x, bz = b.z - z;
        int result = (ax - bx) * (ax + bx) + (az - bz) * (az + bz);
        if (result != 0) return result;
        if (ax < 0) return bx < 0 ? bz - az : -1;
        return bx < 0 ? 1 : az - bz;
    }

    @Test void theOrderIsTheOriginalOne() {
        for (PopulationOrder.Game game : PopulationOrder.Game.values()) for (double[] at : new double[][] {{8, 8}, {-575.5, 672.5}, {729.5, 250.5}, {0, 0}, {-3.25, 15.9}}) {
            List<ChunkPos> original = original(at[0], at[1], 6, game == PopulationOrder.Game.V1_7_10
                    ? (a, b) -> forge1710(a, b, (int) at[0] >> 4, (int) at[1] >> 4)
                    : (a, b) -> Double.compare(square(a, at[0], at[1]), square(b, at[0], at[1])));
            assertEquals(12 * 12, original.size());
            for (int i = 0; i < original.size(); i++) {
                ChunkPos c = original.get(i);
                List<ChunkPos> expected = new ArrayList<>();
                for (ChunkPos p : original.subList(0, i)) if (p.getChessboardDistance(c) <= PopulationOrder.REACH) expected.add(p);
                assertEquals(expected, PopulationOrder.earlier(game, at[0], at[1], 6, c.x, c.z), game + " chunk " + c + " for a player at " + at[0] + " " + at[1]);
            }
        }
    }

    /** A chunk 1.12 never populated (one of its four lies out of view) follows all the others, and is asked for by none. */
    @Test void theEdgeOfTheViewComesLast() {
        List<ChunkPos> before = PopulationOrder.earlier(PopulationOrder.Game.V1_12_2, 8, 8, 4, 4, 0);
        assertEquals(3 * 7, before.size());
        assertTrue(before.contains(new ChunkPos(3, 3)));
        assertFalse(PopulationOrder.earlier(PopulationOrder.Game.V1_12_2, 8, 8, 4, 3, 0).contains(new ChunkPos(4, 0)));
    }
}
