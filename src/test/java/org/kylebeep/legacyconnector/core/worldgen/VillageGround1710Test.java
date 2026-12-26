package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureBoundingBox;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * The height of old village buildings: the lowest row of the box is the first free block over the ground (1.7.10 and 1.12.2 moved every village
 * piece there), and the modern terrain adaptation leaves the ground around it as high as it was.
 */
class VillageGround1710Test {
    /** The top solid block of the level ground around the plot. */
    private static final int GROUND = 70;

    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    /** The top solid block of a column once the piece's terrain adaptation is added to level ground. */
    private static int top(BoundingBox box, int x, int z) {
        for (int y = GROUND + 12; y > GROUND - 12; y--) {
            var pieces = new ObjectArrayList<>(List.of(new Beardifier.Rigid(box, TerrainAdjustment.BEARD_THIN, 0)));
            double adapted = new Beardifier(pieces.iterator(), new ObjectArrayList<net.minecraft.world.level.levelgen.structure.pools.JigsawJunction>().iterator())
                    .compute(new DensityFunction.SinglePointContext(x, y, z));
            if ((GROUND + 0.5 - y) * 0.05 + adapted > 0) return y;
        }
        return Integer.MIN_VALUE;
    }

    private static void groundStays(int width, int height, int depth) {
        BoundingBox box = VillageAdditions.standing(new BoundingBox(0, 0, 0, width - 1, height - 1, depth - 1), 100, GROUND, 200);
        assertEquals(GROUND + 1, box.minY(), "the lowest row lies on the ground");
        assertEquals(height, box.getYSpan());
        for (int x = box.minX() - 14; x <= box.maxX() + 14; x++) {
            for (int z = box.minZ() - 14; z <= box.maxZ() + 14; z++) {
                assertEquals(GROUND, top(box, x, z), width + " by " + depth + " at " + (x - box.minX()) + ", " + (z - box.minZ()));
            }
        }
    }

    @Test
    void theGroundKeepsItsHeightAroundAHouse() {
        groundStays(9, 9, 6);
    }

    @Test
    void theGroundKeepsItsHeightAroundAPost() {
        groundStays(2, 7, 2);
    }

    /** A building that keeps the average in a field of its own and moves its box by it, as vanilla's houses do. */
    private static final class OwnGround extends StructureVillagePieces.Village {
        private int ownGround = -1;

        OwnGround(StructureBoundingBox box) {
            boundingBox = box;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            if (ownGround < 0) {
                ownGround = getAverageGroundLevel(world, box);
                boundingBox.offset(0, ownGround - boundingBox.maxY + 9 - 1, 0);
            }
            return true;
        }
    }

    @Test
    void aBuildingThatAsksForTheGroundStaysOnItsPlot() {
        var house = new OwnGround(new StructureBoundingBox(100, GROUND + 1, 200, 108, GROUND + 9, 205));
        house.mcc$setGroundLevel(GROUND + 1);
        house.addComponentParts(null, new Random(1), new StructureBoundingBox(96, 0, 192, 111, 255, 207));
        assertEquals(GROUND + 1, house.getBoundingBox().minY);
        assertEquals(GROUND + 9, house.getBoundingBox().maxY);
    }
}
