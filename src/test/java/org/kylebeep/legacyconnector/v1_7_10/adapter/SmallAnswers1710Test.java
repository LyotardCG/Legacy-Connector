package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.cpw.mods.fml.common.FMLCommonHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.ICrashCallable;
import legacyconnector.v1_7_10.net.minecraft.block.BlockBeacon;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemBlock;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityBeacon;
import net.neoforged.fml.CrashReportCallables;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.GridWorld1710;
import testmod1710.PlainKinds1710;

/** Single answers of 1.7.10's classes that mods build on. */
class SmallAnswers1710Test {
    private GridWorld1710 world;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void grid() throws Exception {
        world = Allocated.of(GridWorld1710.class).reset();
    }

    @Test
    void aBlockItemKnowsWhereItsBlockFits() {
        var item = new ItemBlock(new PlainKinds1710.Plain());
        world.setBlock(0, 64, 0, Blocks.stone);
        assertTrue(item.func_150936_a(world, 0, 64, 0, 1, null, null), "air above the clicked stone");
        world.setBlock(0, 65, 0, Blocks.stone);
        assertFalse(item.func_150936_a(world, 0, 64, 0, 1, null, null), "stone above it");
        assertTrue(item.func_150936_a(world, 0, 64, 0, 5, null, null), "air beside it");
        world.setBlock(0, 65, 0, Blocks.tallgrass);
        assertTrue(item.func_150936_a(world, 0, 65, 0, 0, null, null), "tall grass gives way itself");
    }

    @Test
    void aRenamedBeaconKeepsItsName() {
        var beacon = new BlockBeacon() { };
        var tile = new TileEntityBeacon();
        world.setBlock(0, 64, 0, beacon);
        world.setTileEntity(0, 64, 0, tile);
        var stack = new ItemStack(Items.stick);
        beacon.onBlockPlacedBy(world, 0, 64, 0, null, stack);
        assertEquals("container.beacon", tile.getInventoryName());
        stack.setStackDisplayName("Tower");
        beacon.onBlockPlacedBy(world, 0, 64, 0, null, stack);
        assertEquals("Tower", tile.getInventoryName());
    }

    @Test
    void aModsLineReachesTheCrashReport() {
        FMLCommonHandler.instance().registerCrashCallable(new ICrashCallable() {
            @Override public String getLabel() { return "Own line"; }
            @Override public String call() { return "own answer"; }
        });
        assertTrue(CrashReportCallables.allCrashCallables().stream().anyMatch(c -> c.getLabel().equals("Own line") && c.get().equals("own answer")));
    }

    @Test
    void itemsMayEditBlocksByDefault() {
        assertTrue(new legacyconnector.v1_7_10.net.minecraft.item.Item().canItemEditBlocks());
    }
}
