package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.NamedMachine;

/** 1.12.2's BlockContainer.harvestBlock: a renamed machine's item keeps the name. */
class NamedTileDrop1122Test {
    private static final BlockPos AT = new BlockPos(1, 64, 2);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static NamedMachine hosted(String name) {
        var machine = new NamedMachine();
        machine.setRegistryName(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("namedtile", name));
        machine.mcc$modern = new Legacy1122PlainBlock(machine, BlockBehaviour.Properties.of());
        return machine;
    }

    private static List<ItemStack> harvest(NamedMachine machine, NamedMachine.Miner miner, NamedMachine.Tile tile) throws ReflectiveOperationException {
        World world = Allocated.of(World.class);
        Allocated.set(world, World.class, "rand", new java.util.Random(1));
        return Block.mcc$captureSpawns(() -> machine.harvestBlock(world, miner, AT, machine.getDefaultState(), tile, new ItemStack(Items.IRON_PICKAXE)));
    }

    @Test
    void theDropCarriesTheTilesName() throws ReflectiveOperationException {
        var machine = hosted("named");
        var miner = Allocated.of(NamedMachine.Miner.class);
        var tile = new NamedMachine.Tile();
        tile.name = "Bob's press";
        var drops = harvest(machine, miner, tile);
        assertEquals(1, drops.size());
        assertEquals(Items.DIAMOND, drops.get(0).getItem());
        assertEquals(3, drops.get(0).getCount());
        assertTrue(drops.get(0).hasDisplayName());
        assertEquals("Bob's press", drops.get(0).getDisplayName());
        assertEquals(1, miner.stats);
        assertEquals(0.005F, miner.exhaustion);
        machine.drops = Items.AIR;
        assertEquals(List.of(), harvest(machine, miner, tile), "nothing dropped, nothing named");
    }

    @Test
    void onlyATileWithANameOfItsOwnChangesTheHarvest() {
        var machine = hosted("plain");
        var tile = new NamedMachine.Tile();
        assertFalse(machine.mcc$namesDrop(tile));
        assertFalse(machine.mcc$namesDrop(null));
        tile.name = "x";
        assertTrue(machine.mcc$namesDrop(tile));
        // without a harvestBlock of the mod's own the modern harvest stays in charge
        assertFalse(Legacy1122BlockCore.overrides(machine, "harvestBlock", World.class, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer.class, BlockPos.class,
                legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState.class, legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity.class, ItemStack.class));
    }
}
