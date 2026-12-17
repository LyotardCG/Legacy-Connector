package org.kylepitcock.legacyconnector.core.flatten;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VanillaFlatteningTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void nearestStatePreservesLegacyMetadataForPropertiesAddedAfterFlattening() {
        var dry = Blocks.OAK_STAIRS.defaultBlockState();
        var waterlogged = dry.setValue(BlockStateProperties.WATERLOGGED, true);
        int expected = VanillaFlattening.legacyKey(dry);

        assertTrue(expected >= 0);
        assertEquals(expected, VanillaFlattening.nearestLegacyKey(waterlogged));
    }

    @Test
    void nearestStateReturnsNoMatchForBlocksAddedAfterFlattening() {
        assertEquals(-1, VanillaFlattening.nearestLegacyKey(Blocks.COPPER_BLOCK.defaultBlockState()));
    }

    @Test
    void damageOfAnItemWithoutFlatteningEntriesIsIrrelevantAndRunsTheFixersOnce() {
        int before = VanillaFlattening.fixerRuns;
        var first = VanillaFlattening.item("minecraft:iron_pickaxe", 0);
        for (int d = 0; d < 40000; d++) assertEquals(first, VanillaFlattening.item("minecraft:iron_pickaxe", d));
        assertEquals(net.minecraft.world.item.Items.IRON_PICKAXE, VanillaFlattening.item("minecraft:iron_pickaxe", 1561));
        assertEquals(net.minecraft.world.item.Items.IRON_PICKAXE, VanillaFlattening.item("minecraft:iron_pickaxe", 32766));
        assertTrue(VanillaFlattening.fixerRuns - before <= 1, "fixer runs: " + (VanillaFlattening.fixerRuns - before));
    }

    @Test
    void flattenedItemsKeepTheirListedDamages() {
        assertEquals(net.minecraft.world.item.Items.RED_WOOL, VanillaFlattening.item("minecraft:wool", 14));
        assertEquals(net.minecraft.world.item.Items.WHITE_WOOL, VanillaFlattening.item("minecraft:wool", 0));
        assertEquals(net.minecraft.world.item.Items.WHITE_WOOL, VanillaFlattening.item("minecraft:wool", 3000));
        assertEquals(net.minecraft.world.item.Items.OAK_LOG, VanillaFlattening.item("minecraft:log", 4)); // unlisted damage: like damage 0
        assertEquals(net.minecraft.world.item.Items.SPRUCE_LOG, VanillaFlattening.item("minecraft:log", 1));
        assertEquals(net.minecraft.world.item.Items.POTION, VanillaFlattening.item("minecraft:potion", 16384 | 5)); // a bare stack has no tag: ItemPotionFix leaves the id
        assertEquals(net.minecraft.world.item.Items.POTION, VanillaFlattening.item("minecraft:potion", 8193));
    }

    /** The canonical damage must not change the answer of the game's own table for any id or damage: the bound is real. */
    @Test
    void canonicalDamageAgreesWithTheFlatteningTable() throws Exception {
        var map = net.minecraft.util.datafix.fixes.ItemStackTheFlatteningFix.class.getDeclaredField("MAP");
        map.setAccessible(true);
        @SuppressWarnings("unchecked")
        var table = (java.util.Map<String, String>) map.get(null);
        int largest = 0;
        for (String key : table.keySet()) largest = Math.max(largest, Integer.parseInt(key.substring(key.indexOf('.') + 1)));
        assertTrue(largest < VanillaFlattening.FLATTENING_DAMAGES, "largest listed damage " + largest);
        for (String key : table.keySet()) {
            String id = key.substring(0, key.indexOf('.'));
            for (int d = 0; d < 40000; d += d < 200 ? 1 : 97) {
                assertEquals(net.minecraft.util.datafix.fixes.ItemStackTheFlatteningFix.updateItem(id, d),
                        net.minecraft.util.datafix.fixes.ItemStackTheFlatteningFix.updateItem(id, VanillaFlattening.canonicalDamage(id, d)), id + ":" + d);
            }
        }
    }
}
