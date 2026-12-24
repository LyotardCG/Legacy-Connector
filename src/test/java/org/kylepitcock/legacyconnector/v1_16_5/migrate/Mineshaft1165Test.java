package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class Mineshaft1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aPieceGivesItsTypesPlanksAndFence() throws Exception {
        Class<?> corridor = Class.forName("net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces$MineShaftCorridor");
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        StructurePiece piece = (StructurePiece) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(corridor);
        var type = Class.forName("net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces$MineShaftPiece").getDeclaredField("type");
        type.setAccessible(true);
        type.set(piece, MineshaftStructure.Type.MESA);
        assertEquals(MineshaftStructure.Type.MESA.getPlanksState(), Mineshaft1165.getPlanksBlock(piece));
        assertEquals(MineshaftStructure.Type.MESA.getFenceState(), Mineshaft1165.getFenceBlock(piece));
    }
}
