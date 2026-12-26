package legacyconnector.v1_6_4.net.minecraft.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_6_4.bridge.EffectNumbers164;

/** Numbers of 1.6.4 and older in effects and particle names, over tables where they differ from 1.7.10's. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class EffectNumbers164Test {
    private static final IdRegistry.Resolver NO_OBJECTS = new IdRegistry.Resolver() {
        public Object block(String n) { return null; }
        public Object item(String n) { return null; }
        public Object biome(String f) { return null; }
        public Object potion(String f) { return null; }
        public Object enchantment(String f) { return null; }
    };

    @BeforeEach
    void tables() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        Ids.useForTest(IdRegistry.vanilla(NO_OBJECTS).logTo(s -> {}), new Block[IdRegistry.Kind.BLOCK.size], new Item[IdRegistry.Kind.ITEM.size]);
        Ids.claimBlock(Blocks.sandstone, 1500); // stands for a mod's block: 1500 here, 24 in 1.7.10
        Ids.claimItem(Items.record_13, 7000 - 256);
    }

    @AfterEach
    void leave() {
        Ids.forgetForTest();
    }

    @Test
    void aBrokenBlock() {
        assertEquals(24 + (1 << 12), EffectNumbers164.data(2001, 1500 + (1 << 12)));
        assertEquals(0, EffectNumbers164.data(2001, 1501), "nobody has it: air, as an empty place in blocksList");
        assertEquals(1500, EffectNumbers164.data(2002, 1500), "another effect's data is no block");
    }

    @Test
    void aRecord() {
        assertEquals(2256, EffectNumbers164.data(1005, 7000));
        assertEquals(0, EffectNumbers164.data(1005, 0), "stops the music");
        assertEquals(0, EffectNumbers164.data(1005, 7001));
    }

    @Test
    void particleNames() {
        assertEquals("blockcrack_24_2", EffectNumbers164.particle("tilecrack_1500_2"));
        assertEquals("iconcrack_2256", EffectNumbers164.particle("iconcrack_7000"));
        assertEquals("iconcrack_2256_3", EffectNumbers164.particle("iconcrack_7000_3"));
        assertEquals("flame", EffectNumbers164.particle("flame"));
        assertNull(EffectNumbers164.particle(null));
    }
}
