package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.loot.LootTable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/** The loot table helpers mods call at run time to write the tables of a pack they fill themselves. */
class BlockLoot1192Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** A bed drops from its head only (Paladin's Furniture: beds and bathtubs), written the way the mod writes it. */
    @Test
    void aTableOfOneStateValueNamesTheItemAndTheState() {
        String json = Loot1192.serialize(BlockLoot1192.createSinglePropConditionTable(Blocks.RED_BED, BedBlock.PART, BedPart.HEAD).build()).toString();
        assertEquals(true, json.contains("minecraft:red_bed") && json.contains("\"part\":\"head\""), json);
    }

    /** Every row of the forward tables names a helper that exists and answers a table. */
    @Test
    void everyHelperOfTheTablesBuilds() throws Exception {
        int asked = 0;
        for (String stage : List.of("1.18.2", "1.19.2")) {
            for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/" + stage + "/mc-calls.tsv"))) {
                String[] f = l.split("\t");
                if (!f[0].equals("net/minecraft/data/loot/BlockLoot") || !f[2].endsWith("LootTable$Builder;")) continue;
                Type[] params = Type.getArgumentTypes(f[2]);
                Class<?>[] types = new Class<?>[params.length];
                Object[] args = new Object[params.length];
                for (int i = 0; i < params.length; i++) {
                    types[i] = params[i].getSort() == Type.ARRAY ? float[].class : Class.forName(params[i].getClassName());
                    args[i] = sample(f[1], types[i]);
                }
                Object table = Class.forName(f[3].replace('/', '.')).getMethod(f[4], types).invoke(null, args);
                assertNotNull(((LootTable.Builder) table).build(), f[1]);
                asked++;
            }
        }
        assertFalse(asked < 30, "helpers asked: " + asked);
    }

    private static Object sample(String helper, Class<?> type) {
        if (type == net.minecraft.world.level.block.Block.class) {
            return switch (helper) {
                case "createSlabItemTable" -> Blocks.STONE_SLAB;
                case "createDoorTable" -> Blocks.OAK_DOOR;
                case "createCandleDrops" -> Blocks.CANDLE;
                case "createStemDrops", "createAttachedStemDrops" -> Blocks.MELON_STEM;
                case "createCaveVinesDrop" -> Blocks.CAVE_VINES;
                case "createBeeNestDrop", "createBeeHiveDrop" -> Blocks.BEE_NEST;
                case "createShulkerBoxDrop" -> Blocks.SHULKER_BOX;
                case "createBannerDrop" -> Blocks.WHITE_BANNER;
                case "createGlowLichenDrops", "createMultifaceBlockDrops" -> Blocks.GLOW_LICHEN;
                case "createDoublePlantShearsDrop", "createDoublePlantWithSeedDrops" -> Blocks.TALL_GRASS;
                case "createSinglePropConditionTable" -> Blocks.RED_BED;
                default -> Blocks.STONE;
            };
        }
        if (type == net.minecraft.world.level.block.state.properties.Property.class) return BedBlock.PART;
        if (type == Comparable.class) return BedPart.HEAD;
        if (type == float[].class) return new float[] {0.05F, 0.0625F, 0.083333336F, 0.1F};
        if (type == net.minecraft.world.level.storage.loot.providers.number.NumberProvider.class) {
            return net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(2);
        }
        if (type == net.minecraft.world.level.storage.loot.predicates.LootItemCondition.Builder.class) {
            return net.minecraft.world.level.storage.loot.predicates.ExplosionCondition.survivesExplosion();
        }
        if (type == net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer.Builder.class) {
            return net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(Items.STICK);
        }
        return Items.STICK;
    }
}
