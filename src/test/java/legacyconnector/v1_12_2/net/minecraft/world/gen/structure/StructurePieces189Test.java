package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructurePieces189.Kind;
import org.junit.jupiter.api.Test;

/** The metadata 1.8's structure pieces turned themselves (the side is the piece's horizontal direction index; 2, north, is the way pieces are written). */
class StructurePieces189Test {
    @Test
    void northIsAsWritten() {
        for (Kind kind : Kind.values()) for (int meta = 0; meta < 16; meta++) assertEquals(meta, StructurePieces189.turn(2, kind, meta));
    }

    @Test
    void southTurnsRoundAndOtherBlocksStay() {
        assertEquals(3, StructurePieces189.turn(0, Kind.STAIRS, 2));
        assertEquals(2, StructurePieces189.turn(0, Kind.STAIRS, 3));
        assertEquals(3, StructurePieces189.turn(0, Kind.LADDER, 2));
        assertEquals(1, StructurePieces189.turn(1, Kind.RAIL, 0));
        for (int side = 0; side < 4; side++) assertEquals(7, StructurePieces189.turn(side, Kind.OTHER, 7));
    }
}
