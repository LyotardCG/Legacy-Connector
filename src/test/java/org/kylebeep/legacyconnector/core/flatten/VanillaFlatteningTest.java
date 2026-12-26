package org.kylebeep.legacyconnector.core.flatten;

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

    /** Metadata as 1.7.10 and 1.12.2 wrote it: 1 east, 2 west, 3 south, 4 north for what hangs on a wall. */
    @Test
    void wallTorchesLeversAndButtonsFaceAwayFromTheWallOfTheirMetadata() {
        var facing = BlockStateProperties.HORIZONTAL_FACING;
        var face = BlockStateProperties.ATTACH_FACE;
        net.minecraft.core.Direction[] sides = {net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.NORTH};
        for (int meta = 1; meta <= 4; meta++) {
            for (int id : new int[] {50, 75, 76, 69, 77, 143}) {
                var state = VanillaFlattening.state(id, meta);
                assertEquals(sides[meta - 1], state.getValue(facing), id + ":" + meta);
                if (state.hasProperty(face)) assertEquals(net.minecraft.world.level.block.state.properties.AttachFace.WALL, state.getValue(face));
                assertEquals(id << 4 | meta, VanillaFlattening.legacyKey(state));
            }
        }
        for (int meta : new int[] {5, 6}) assertEquals(net.minecraft.world.level.block.state.properties.AttachFace.FLOOR, VanillaFlattening.state(69, meta).getValue(face));
        for (int meta : new int[] {0, 7}) assertEquals(net.minecraft.world.level.block.state.properties.AttachFace.CEILING, VanillaFlattening.state(69, meta).getValue(face));
        for (int id : new int[] {54, 61, 65, 68}) assertEquals(id << 4 | 2, VanillaFlattening.legacyKey(VanillaFlattening.state(id, 2)));
    }

    /** What today's loot tables drop, under the name and damage a legacy drop handler compares with: items split or renamed since (#721). */
    @Test
    void todaysDropsHaveTheirOldNameAndDamage() {
        var old = VanillaFlattening.reverseItems(List.of("minecraft:dye", "minecraft:fish", "minecraft:cooked_fished", "minecraft:sapling", "minecraft:melon", "minecraft:flint",
                "minecraft:gravel", "minecraft:redstone", "minecraft:glowstone_dust", "minecraft:nether_wart", "minecraft:wheat_seeds", "minecraft:stick", "minecraft:apple",
                "minecraft:quartz", "minecraft:clay_ball", "minecraft:reeds", "minecraft:web", "minecraft:cobblestone", "minecraft:coal"));
        var items = new Object[][] {{"lapis_lazuli", "dye", 4}, {"cocoa_beans", "dye", 3}, {"bone_meal", "dye", 15}, {"ink_sac", "dye", 0}, {"red_dye", "dye", 1},
                {"cod", "fish", 0}, {"salmon", "fish", 1}, {"cooked_cod", "cooked_fished", 0}, {"cooked_salmon", "cooked_fished", 1}, {"oak_sapling", "sapling", 0},
                {"dark_oak_sapling", "sapling", 5}, {"melon_slice", "melon", 0}, {"flint", "flint", 0}, {"gravel", "gravel", 0}, {"redstone", "redstone", 0},
                {"glowstone_dust", "glowstone_dust", 0}, {"nether_wart", "nether_wart", 0}, {"wheat_seeds", "wheat_seeds", 0}, {"stick", "stick", 0}, {"apple", "apple", 0},
                {"quartz", "quartz", 0}, {"clay_ball", "clay_ball", 0}, {"sugar_cane", "reeds", 0}, {"cobweb", "web", 0}, {"cobblestone", "cobblestone", 0}, {"coal", "coal", 0}};
        for (Object[] row : items) {
            Object[] found = old.get(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace((String) row[0])));
            org.junit.jupiter.api.Assertions.assertNotNull(found, (String) row[0]);
            assertEquals("minecraft:" + row[1] + ":" + row[2], found[0] + ":" + found[1], (String) row[0]);
        }
    }

    @Test
    void aTorchWithoutADirectionStands() {
        assertEquals(Blocks.TORCH.defaultBlockState(), VanillaFlattening.state(50, 0));
        assertEquals(Blocks.TORCH.defaultBlockState(), VanillaFlattening.state(50, 5));
        assertEquals(Blocks.REDSTONE_TORCH.defaultBlockState(), VanillaFlattening.state(76, 0));
        assertEquals(false, VanillaFlattening.state(75, 0).getValue(BlockStateProperties.LIT));
        assertEquals(50 << 4 | 5, VanillaFlattening.legacyKey(Blocks.TORCH.defaultBlockState()));
    }

    @Test
    void aTorchWithoutADirectionTakesTheFirstWallOf1710() {
        var pos = net.minecraft.core.BlockPos.ZERO;
        var torch = Blocks.TORCH.defaultBlockState();
        var unlit = VanillaFlattening.state(75, 0);
        assertEquals(VanillaFlattening.state(50, 1), org.kylebeep.legacyconnector.core.LegacyTorchSupport.attach(torch, pos, (at, side) -> true));
        assertEquals(VanillaFlattening.state(50, 2), org.kylebeep.legacyconnector.core.LegacyTorchSupport.attach(torch, pos, (at, side) -> !at.equals(pos.west())));
        assertEquals(VanillaFlattening.state(50, 3), org.kylebeep.legacyconnector.core.LegacyTorchSupport.attach(torch, pos, (at, side) -> at.getZ() != 0));
        assertEquals(VanillaFlattening.state(75, 4), org.kylebeep.legacyconnector.core.LegacyTorchSupport.attach(unlit, pos, (at, side) -> at.equals(pos.south())));
        assertEquals(torch, org.kylebeep.legacyconnector.core.LegacyTorchSupport.attach(torch, pos, (at, side) -> false));
        assertEquals(VanillaFlattening.state(50, 3), org.kylebeep.legacyconnector.core.LegacyTorchSupport.attach(VanillaFlattening.state(50, 3), pos, (at, side) -> true));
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
    void damageOfAnItemWithoutFlatteningEntriesIsIrrelevant() {
        var first = VanillaFlattening.item("minecraft:iron_pickaxe", 0);
        for (int d = 0; d < 40000; d++) assertEquals(first, VanillaFlattening.item("minecraft:iron_pickaxe", d));
        assertEquals(net.minecraft.world.item.Items.IRON_PICKAXE, VanillaFlattening.item("minecraft:iron_pickaxe", 1561));
        assertEquals(net.minecraft.world.item.Items.IRON_PICKAXE, VanillaFlattening.item("minecraft:iron_pickaxe", 32766));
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

    /** The double slab lost its item in 1.13: a recipe that made one gave nothing. */
    @Test
    void aDoubleSlabIsTheFullBlock() {
        assertEquals(net.minecraft.world.item.Items.SMOOTH_STONE, VanillaFlattening.item("minecraft:double_stone_slab", 8));
        assertEquals(net.minecraft.world.item.Items.SMOOTH_SANDSTONE, VanillaFlattening.item("double_stone_slab", 9));
        assertEquals(net.minecraft.world.item.Items.SMOOTH_QUARTZ, VanillaFlattening.item("minecraft:double_stone_slab", 15));
        assertEquals(net.minecraft.world.item.Items.SMOOTH_STONE, VanillaFlattening.item("minecraft:double_stone_slab", 0));
        assertEquals(net.minecraft.world.item.Items.SMOOTH_STONE, VanillaFlattening.item("minecraft:double_stone_slab", 32767));
        assertEquals(net.minecraft.world.item.Items.BIRCH_PLANKS, VanillaFlattening.item("minecraft:double_wooden_slab", 2));
        assertEquals(net.minecraft.world.item.Items.SMOOTH_STONE_SLAB, VanillaFlattening.item("minecraft:stone_slab", 0));
    }

    /** Bricks are no double slab to legacy code, whichever name is asked first; smooth stone had no other name. */
    @Test
    void onlyTheSmoothDoubleSlabsAreReadBackAsOnes() {
        var old = VanillaFlattening.reverseItems(List.of("minecraft:double_stone_slab", "minecraft:double_wooden_slab", "minecraft:brick_block", "minecraft:planks"));
        assertEquals("minecraft:brick_block", old.get(net.minecraft.world.item.Items.BRICKS)[0]);
        assertEquals("minecraft:planks", old.get(net.minecraft.world.item.Items.OAK_PLANKS)[0]);
        assertEquals("minecraft:double_stone_slab", old.get(net.minecraft.world.item.Items.SMOOTH_STONE)[0]);
        assertEquals(8, old.get(net.minecraft.world.item.Items.SMOOTH_STONE)[1]);
        assertEquals(9, old.get(net.minecraft.world.item.Items.SMOOTH_SANDSTONE)[1]);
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

    /** The table that stands in for the data fixers gives their answer for every item and block name of the flattening and every later rename. */
    @Test
    void namesOfStacksAreWhatTheDataFixersMakeOfThem() throws Exception {
        var names = new java.util.TreeSet<>(VanillaFlattening.LATER_NAMES.keySet());
        var ids = net.minecraft.util.datafix.fixes.ItemIdFix.class.getDeclaredField("ITEM_NAMES");
        ids.setAccessible(true);
        for (Object name : ((java.util.Map<?, ?>) ids.get(null)).values()) names.add((String) name);
        var fixers = net.minecraft.util.datafix.DataFixers.getDataFixer();
        int now = SharedConstants.getCurrentVersion().getDataVersion().getVersion();
        for (String name : names) {
            for (int damage : new int[] {0, 1, 3, 8}) {
                var stack = new net.minecraft.nbt.CompoundTag();
                stack.putString("id", name);
                stack.putByte("Count", (byte) 1);
                stack.putShort("Damage", (short) damage);
                String fixed = fixers.update(net.minecraft.util.datafix.fixes.References.ITEM_STACK,
                        new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NbtOps.INSTANCE, stack), 1343, now).get("id").asString("");
                assertEquals(fixed, VanillaFlattening.upgradedItem(name, damage), name + ":" + damage);
            }
        }
    }

    /** Without the fixers a block has at least its own block; only a cauldron with water is an empty one. */
    @Test
    void blocksWithoutTheDataFixersAreTheSameBlocks() {
        for (int key = 0; key < 4096; key++) {
            var tag = net.minecraft.util.datafix.fixes.BlockStateData.getTag(key);
            var fixed = VanillaFlattening.upgrade(tag);
            if (fixed == null || fixed.is(Blocks.WATER_CAULDRON)) continue;
            assertEquals(fixed.getBlock(), VanillaFlattening.withoutFixers(tag).getBlock(), (key >> 4) + ":" + (key & 15));
        }
    }
}
