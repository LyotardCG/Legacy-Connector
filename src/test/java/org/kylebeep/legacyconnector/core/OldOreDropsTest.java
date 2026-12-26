package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Legacy mods see the ore block where iron and gold ore drop raw metal today (#721). */
class OldOreDropsTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void rawMetalOfTheGamesOresIsShownAsTheOre() {
        var iron = OldOreDrops.asBefore(Blocks.DEEPSLATE_IRON_ORE.defaultBlockState(), new ItemStack(Items.RAW_IRON, 3));
        assertSame(Items.DEEPSLATE_IRON_ORE, iron.getItem());
        assertSame(Items.IRON_ORE, OldOreDrops.asBefore(Blocks.IRON_ORE.defaultBlockState(), new ItemStack(Items.RAW_IRON)).getItem());
        assertEquals(3, iron.getCount());
        assertSame(Items.GOLD_ORE, OldOreDrops.asBefore(Blocks.GOLD_ORE.defaultBlockState(), new ItemStack(Items.RAW_GOLD)).getItem());
        assertSame(Items.RAW_IRON, OldOreDrops.asNow(iron).getItem());
        assertEquals(3, OldOreDrops.asNow(iron).getCount());
    }

    @Test
    void onlyIronAndGoldOreDroppedThemselves() {
        for (var ore : java.util.List.of(Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE)) org.junit.jupiter.api.Assertions.assertTrue(OldOreDrops.droppedItself(ore));
        org.junit.jupiter.api.Assertions.assertFalse(OldOreDrops.droppedItself(Blocks.COPPER_ORE));
        org.junit.jupiter.api.Assertions.assertFalse(OldOreDrops.droppedItself(Blocks.NETHER_GOLD_ORE));
    }

    /** A mod of 1.13.2 to 1.16.5 that multiplies what is not the ore itself leaves iron alone, as when iron ore dropped itself. */
    @Test
    void inPlaceHandlersSeeTheOreThatDroppedItself() {
        for (var ore : java.util.List.of(Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE)) {
            var out = OldOreDrops.through(ore.defaultBlockState(), it.unimi.dsi.fastutil.objects.ObjectArrayList.of(new ItemStack(Items.RAW_IRON, 2)), shown -> {
                for (var s : shown) if (s.getItem() != ore.asItem()) s.setCount(s.getCount() * 3);
                shown.add(new ItemStack(Items.DIAMOND));
                return shown;
            });
            assertEquals(2, out.size());
            assertSame(Items.RAW_IRON, out.get(0).getItem());
            assertEquals(2, out.get(0).getCount());
            assertSame(Items.DIAMOND, out.get(1).getItem());
        }
    }

    @Test
    void aReplacedOreStaysReplacedAndOtherDropsAreHandedOverAsTheyAre() {
        var smelted = OldOreDrops.through(Blocks.GOLD_ORE.defaultBlockState(), it.unimi.dsi.fastutil.objects.ObjectArrayList.of(new ItemStack(Items.RAW_GOLD)),
                shown -> it.unimi.dsi.fastutil.objects.ObjectArrayList.of(new ItemStack(shown.get(0).is(Items.GOLD_ORE) ? Items.GOLD_INGOT : Items.DIRT)));
        assertSame(Items.GOLD_INGOT, smelted.get(0).getItem());
        var coal = it.unimi.dsi.fastutil.objects.ObjectArrayList.of(new ItemStack(Items.COAL));
        assertSame(coal, OldOreDrops.through(Blocks.COAL_ORE.defaultBlockState(), coal, shown -> shown));
        assertSame(coal, OldOreDrops.through(null, coal, shown -> shown));
    }

    @Test
    void otherDropsStay() {
        assertNull(OldOreDrops.asBefore(Blocks.COAL_ORE.defaultBlockState(), new ItemStack(Items.COAL)));
        assertNull(OldOreDrops.asBefore(Blocks.IRON_ORE.defaultBlockState(), new ItemStack(Items.IRON_ORE)), "silk touch");
        assertNull(OldOreDrops.asBefore(Blocks.CHEST.defaultBlockState(), new ItemStack(Items.RAW_IRON)), "an item, not an ore's drop");
        assertNull(OldOreDrops.asBefore(Blocks.COPPER_ORE.defaultBlockState(), new ItemStack(Items.RAW_COPPER)), "no copper before 1.17");
        var ingot = new ItemStack(Items.IRON_INGOT);
        assertSame(ingot, OldOreDrops.asNow(ingot));
    }
}
