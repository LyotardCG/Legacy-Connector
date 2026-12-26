package legacyconnector.v1_6_4.facade.net.minecraft.world.gen.structure;

import java.util.ArrayList;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureStrongholdPieces;

/** Facade of the 1.7.10 shim's stronghold start (up to 1.6.4 {@code ComponentStrongholdStairs2}). See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class StructureStrongholdPieces$Stairs2 {
    private StructureStrongholdPieces$Stairs2() {}

    /** The rooms still to lay out: the field was an {@code ArrayList} up to 1.6.4, a {@code List} since. */
    public static ArrayList mcc$get$field_75026_c(StructureStrongholdPieces.Stairs2 self) {
        return (ArrayList) self.field_75026_c;
    }

    public static void mcc$set$field_75026_c(StructureStrongholdPieces.Stairs2 self, ArrayList pieces) {
        self.field_75026_c = pieces;
    }
}
