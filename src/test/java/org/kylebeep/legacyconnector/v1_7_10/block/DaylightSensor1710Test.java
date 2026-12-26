package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityDaylightDetector;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.GridWorld1710;
import testmod1710.Sensors1710;

/** A mod's daylight sensor has what 1.7.10's class gave it; the shell left it a full block with one icon that never gave a signal. */
class DaylightSensor1710Test {
    private GridWorld1710 world;
    private Sensors1710.Inverted sensor;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void grid() throws Exception {
        world = Allocated.of(GridWorld1710.class).reset();
        sensor = new Sensors1710.Inverted();
    }

    @Test
    void itIsSixPixelsHighBeforeAndAfterTheWorldIsAsked() {
        assertEquals(0.375, sensor.getBlockBoundsMaxY(), "the box the model is made from");
        sensor.setBlockBounds(0, 0, 0, 1, 1, 1);
        sensor.setBlockBoundsBasedOnState(world, 0, 64, 0);
        assertEquals(0.375, sensor.getBlockBoundsMaxY());
        assertFalse(sensor.isOpaqueCube());
        assertFalse(sensor.renderAsNormalBlock());
        assertSame(CreativeTabs.tabRedstone, sensor.getCreativeTabToDisplayOn());
    }

    @Test
    void theTopHasItsOwnIcon() {
        sensor.setBlockTextureName("mod:sensor");
        sensor.registerBlockIcons(Sensors1710.Named::new);
        assertEquals("mod:sensor_top", sensor.getIcon(1, 0).getIconName());
        for (int side : new int[] {0, 2, 3, 4, 5}) assertEquals("mod:sensor_side", sensor.getIcon(side, 0).getIconName());
    }

    @Test
    void theSignalIsTheMetadata() {
        world.setBlock(0, 64, 0, sensor, 11, 3);
        assertTrue(sensor.canProvidePower());
        assertEquals(11, sensor.isProvidingWeakPower(world, 0, 64, 0, 2));
    }

    @Test
    void theTileEntityAsksItsBlockEveryTwentyTicks() {
        world.setBlock(0, 64, 0, sensor);
        var tile = new TileEntityDaylightDetector();
        world.setTileEntity(0, 64, 0, tile);
        for (world.time = 1; world.time <= 40; world.time++) tile.updateEntity();
        assertEquals(2, sensor.asked);
    }

    @Test
    void aModsSensorGetsTheTileEntityAndTheGamesOwnStaysTheGames() {
        assertInstanceOf(TileEntityDaylightDetector.class, sensor.createNewTileEntity(world, 0));
        assertEquals(null, Blocks.daylight_detector.createNewTileEntity(world, 0), "its tile entity is the modern one");
        Blocks.daylight_detector.func_149957_e(null, 0, 64, 0); // the modern sensor works its signal out itself: nothing is touched
    }
}
