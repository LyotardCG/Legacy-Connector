package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFalling;
import legacyconnector.v1_12_2.net.minecraft.block.SoundType;
import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.BareKinds1122;

/** What 1.12.2's constructors set, and what only its registration of the game's own block set (a mod's subclass went without that). */
class ConstructorValues1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static float hardness(Block b) {
        return b.getBlockHardness(b.getDefaultState(), null, null);
    }

    @Test
    void theRegistrationSetTheSound() {
        for (Block b : new Block[] {new BareKinds1122.Button(), new BareKinds1122.Bush(), new BareKinds1122.Sapling(), new BareKinds1122.Grass(),
                new BareKinds1122.Dirt()}) assertSame(SoundType.STONE, b.getSoundType(), b.getClass().getSimpleName());
    }

    @Test
    void theRegistrationSetHardnessAndLight() {
        assertEquals(0.0F, hardness(new BareKinds1122.Banner()));
        assertEquals(0.0F, hardness(new BareKinds1122.Chest()));
        assertEquals(0, new BareKinds1122.Rod().getLightValue(null));
    }

    @Test
    void tabs() {
        assertNull(new BareKinds1122.Furnace().getCreativeTab());
        assertSame(CreativeTabs.BUILDING_BLOCKS, new BareKinds1122.Ice().getCreativeTab());
        assertSame(CreativeTabs.REDSTONE, new BareKinds1122.Sensor().getCreativeTab());
    }

    @Test
    void theSensorSetsItsOwn() {
        Block sensor = new BareKinds1122.Sensor();
        assertSame(SoundType.WOOD, sensor.getSoundType());
        assertEquals(0.2F, hardness(sensor));
        assertEquals("tile.daylightDetector", sensor.getTranslationKey());
    }

    @Test
    void mapColours() {
        assertSame(MapColor.BLACK, colour(new BareKinds1122.Egg()));
        assertSame(MapColor.NETHERRACK, colour(new BareKinds1122.Magma()));
        assertSame(MapColor.QUARTZ, colour(new BareKinds1122.Quartz()));
    }

    /** The egg falls by itself: a mod that asks for falling blocks does not get it. */
    @Test
    void theEggIsNoFallingBlock() {
        Block egg = new BareKinds1122.Egg();
        assertFalse(egg instanceof BlockFalling);
        assertEquals(5, egg.tickRate(null));
    }

    private static MapColor colour(Block b) {
        return b.getMapColor(b.getDefaultState(), null, null);
    }
}
