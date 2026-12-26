package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod writes the material of a block (1.19.2's {@code BlockBehaviour.material}); the writes to a state's own fields need the game's mixins (client scenario). */
class MaterialWrites1192Test {
    @BeforeAll
    static void boot() throws Exception {
        Worldgen1192Test.bootstrap();
    }

    @Test
    void aBlockAnswersTheMaterialWrittenAndItsStatesKeepTheirs() {
        Materials1192.setMaterial(Blocks.TUFF, LegacyMaterial1192.WOOD);
        assertSame(LegacyMaterial1192.WOOD, Materials1192.material(Blocks.TUFF));
        assertSame(LegacyMaterial1192.STONE, Materials1192.getMaterial(Blocks.TUFF.defaultBlockState()), "a state has its own field");
        Materials1192.setMaterial(Blocks.TUFF, LegacyMaterial1192.STONE);
    }

    @Test
    void theNoteBlockSoundFollowsTheMaterialUnlessTheBlockItselfChoseIt() {
        assertEquals(NoteBlockInstrument.BASS, Materials1192.instrumentAfter(NoteBlockInstrument.BASEDRUM, LegacyMaterial1192.WOOD));
        assertEquals(NoteBlockInstrument.HARP, Materials1192.instrumentAfter(NoteBlockInstrument.BASS, LegacyMaterial1192.METAL));
        assertEquals(NoteBlockInstrument.BELL, Materials1192.instrumentAfter(NoteBlockInstrument.BELL, LegacyMaterial1192.WOOD), "the gold block is asked for before the material");
    }
}
