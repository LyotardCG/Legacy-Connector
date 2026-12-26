package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.net.minecraft.block.BlockDoublePlant;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSand;
import legacyconnector.v1_7_10.net.minecraft.block.BlockStainedGlassPane;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTallGrass;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a mod's plant, sand or pane says of its kind (the name in a tooltip, the picked item, the drop), as in 1.7.10. */
class PlantPick1710Test {
    private static final class Pane extends BlockStainedGlassPane {}

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    @Test
    void theDropDamages() {
        BlockDoublePlant tall = new BlockDoublePlant();
        assertEquals(5, tall.damageDropped(5));
        assertEquals(0, tall.damageDropped(8 | 3), "the upper half's low bits are its facing");
        assertEquals(1, new BlockSand().damageDropped(1));
        assertEquals(14, new Pane().damageDropped(14));
    }

    @Test
    void theGrassKeepsItsOwnRule() throws ReflectiveOperationException {
        var world = legacyconnector.v1_7_10.net.minecraft.world.World.class;
        assertSame(BlockTallGrass.class, BlockTallGrass.class.getMethod("getDamageValue", world, int.class, int.class, int.class).getDeclaringClass());
        assertSame(BlockDoublePlant.class, BlockDoublePlant.class.getMethod("getDamageValue", world, int.class, int.class, int.class).getDeclaringClass());
    }
}
