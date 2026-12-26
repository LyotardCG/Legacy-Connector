package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Solidity1122;

/** 1.12.2's materials: their map colours, what they answer, and what a mod's block of one is in the game. */
class Materials1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void mapColours() {
        assertSame(MapColor.WOOD, Material.WOOD.getMaterialMapColor());
        assertSame(MapColor.TNT, Material.LAVA.getMaterialMapColor());
        assertSame(MapColor.FOLIAGE, Material.GOURD.getMaterialMapColor());
        assertSame(MapColor.AIR, Material.GLASS.getMaterialMapColor());
        assertSame(MapColor.STONE, Material.ROCK.getMaterialMapColor());
        for (int i = 0; i <= 51; i++) assertEquals(MapColor.COLORS[i].colorValue, MapColor.COLORS[i].mcc$modern().col, "colour " + i);
    }

    @Test
    void whatTheyAnswer() {
        for (var m : new Material[] {Material.WATER, Material.LAVA, Material.LEAVES, Material.GLASS, Material.TNT, Material.ICE, Material.CACTUS}) assertTrue(m.blocksLight());
        for (var m : new Material[] {Material.AIR, Material.PLANTS, Material.CIRCUITS, Material.SNOW, Material.PORTAL}) {
            assertFalse(m.blocksLight());
            assertFalse(m.isSolid());
            assertFalse(m.blocksMovement());
        }
        assertTrue(Material.WEB.isSolid());
        assertFalse(Material.WEB.blocksMovement());
        assertTrue(Material.WATER.isLiquid());
        assertFalse(Material.WATER.isSolid());
        assertTrue(Material.GLASS.isAdventureModeExempt());
        assertFalse(Material.ROCK.isAdventureModeExempt());
    }

    /** One of the flags the game keeps to itself. */
    private static boolean is(Block block, String flag) {
        var p = BlockBehaviour.Properties.of();
        BlockBridge1122.solidity(p, block, block.getMaterialLegacy());
        try {
            var field = BlockBehaviour.Properties.class.getDeclaredField(flag);
            field.setAccessible(true);
            return field.getBoolean(p);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void theBoxStopsAnEntityNotTheMaterial() {
        assertTrue(is(new Solidity1122.Box(), "hasCollision"), "the default box");
        assertFalse(is(new Solidity1122.Ghost(), "hasCollision"));
        assertFalse(is(new Solidity1122.Torch(), "hasCollision"));
        assertFalse(is(new Solidity1122.Layer(), "hasCollision"), "its host asks for its box");
        assertFalse(is(new Solidity1122.Portal(), "hasCollision"), "an entity falls into an end portal");
        for (var block : new Block[] {new Solidity1122.Box(), new Solidity1122.Ghost(), new Solidity1122.Layer()}) assertTrue(is(block, "forceSolidOff"));
        assertFalse(is(new Solidity1122.Stone(), "forceSolidOff"));
        assertTrue(is(new Solidity1122.Stone(), "hasCollision"));
    }

    @Test
    void stairsHaveTheColourOfTheirBlock() {
        var steps = new Solidity1122.Steps(new Solidity1122.Painted());
        assertSame(MapColor.BLUE_STAINED_HARDENED_CLAY, steps.getMapColor(steps.getDefaultState(), null, null));
    }

    @Test
    void theColourReachesTheGame() {
        assertSame(net.minecraft.world.level.material.MapColor.STONE, BlockBridge1122.mapColor(new Solidity1122.Stone(), Material.ROCK));
        assertSame(net.minecraft.world.level.material.MapColor.TERRACOTTA_BLUE, BlockBridge1122.mapColor(new Solidity1122.Painted(), Material.ROCK));
    }
}
