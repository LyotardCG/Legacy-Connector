package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.Test;

/**
 * The layer places a legacy village piece chunk by chunk, each time a fresh component asked with that chunk's box only. A component that
 * keeps its ground average in a field of its own (mods' village houses do) must still get one height for the whole piece: the planned
 * street ground, the same answer for every chunk, without reading the world.
 */
class VillagePlannedGround1122Test {
    /** A mod's village house: its own ground field, filled from the inherited average as 1.12 mods did. */
    static final class ModHouse extends StructureVillagePieces.Village {
        int ownGround = -1;
        final StructureBoundingBox planned;

        ModHouse(StructureBoundingBox box) {
            this.boundingBox = box;
            this.planned = new StructureBoundingBox(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox chunkBox) {
            if (ownGround < 0) {
                ownGround = getAverageGroundLevel(worldIn, chunkBox);
                if (ownGround < 0) return true;
                boundingBox.offset(0, ownGround - boundingBox.maxY + 9 - 1, 0);
            }
            return true;
        }
    }

    @Test
    void plannedPieceBuildsAtItsStreetInEveryChunk() {
        StructureBoundingBox chunkA = new StructureBoundingBox(112, 0, -2688, 127, 255, -2673);
        StructureBoundingBox chunkB = new StructureBoundingBox(128, 0, -2672, 143, 255, -2657);
        for (StructureBoundingBox chunk : new StructureBoundingBox[] {chunkA, chunkB}) {
            // a fresh component per chunk, as the layer builds them
            ModHouse house = new ModHouse(new StructureBoundingBox(126, 64, -2677, 137, 72, -2666));
            house.mcc$setGroundLevel(64);
            // a world of null: any world read would throw, so the answer must come from the plan alone
            assertTrue(house.addComponentParts(null, new Random(1), chunk));
            assertEquals(64, house.ownGround);
            assertEquals(64, house.getBoundingBox().minY, "the house stays on its planned street");
            assertEquals(72, house.getBoundingBox().maxY);
        }
    }
}
