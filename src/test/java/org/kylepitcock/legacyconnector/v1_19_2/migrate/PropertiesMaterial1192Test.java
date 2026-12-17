package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** ATM7 run 86: a library copying a vanilla block's properties reads {@code block.properties.material}; it answers the block's 1.19.2 material. */
class PropertiesMaterial1192Test {
    @BeforeAll
    static void boot() throws Exception {
        Worldgen1192Test.bootstrap();
    }

    @Test
    void aVanillaBlocksPropertiesAnswerItsMaterial() {
        assertSame(LegacyMaterial1192.STONE, Materials1192.propertiesMaterial(Blocks.STONE.properties()));
        assertSame(LegacyMaterial1192.WOOD, Materials1192.propertiesMaterial(Blocks.OAK_PLANKS.properties()));
    }

    @Test
    void propertiesMadeFromAMaterialAnswerIt() {
        BlockBehaviour.Properties p = Materials1192.of(LegacyMaterial1192.GLASS);
        assertSame(LegacyMaterial1192.GLASS, Materials1192.propertiesMaterial(p));
    }
}
