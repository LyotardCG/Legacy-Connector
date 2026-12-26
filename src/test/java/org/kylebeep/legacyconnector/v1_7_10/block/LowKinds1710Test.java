package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.LowKinds1710;

/**
 * What 1.7.10's constructors gave a mod's block built on a vanilla one: the box (without it a low block was drawn and selected as a full one) and the
 * material (with the wrong one a mod's tall grass could not be built over).
 */
class LowKinds1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void box(Block block, double side, double top) {
        String kind = block.getClass().getSimpleName();
        assertEquals(side, block.getBlockBoundsMinX(), 1e-6, kind);
        assertEquals(1 - side, block.getBlockBoundsMaxZ(), 1e-6, kind);
        assertEquals(0, block.getBlockBoundsMinY(), 1e-6, kind);
        assertEquals(top, block.getBlockBoundsMaxY(), 1e-6, kind);
    }

    @Test
    void theyAreAsLowAsTheirKind() {
        box(new LowKinds1710.Grass(), 0.1, 0.8);
        box(new LowKinds1710.Bush(), 0.1, 0.8);
        box(new LowKinds1710.Wire(), 0, 0.0625);
        box(new LowKinds1710.Table(), 0, 0.75);
        box(new LowKinds1710.Repeater(), 0, 0.125);
        assertEquals(0, new LowKinds1710.Table().getLightOpacity(), "light passes the enchanting table");
        assertSame(CreativeTabs.tabDecorations, new LowKinds1710.Table().getCreativeTabToDisplayOn());
    }

    private static void made(Block block, Material material, boolean builtOver) {
        String kind = block.getClass().getSimpleName();
        assertSame(material, block.getMaterial(), kind);
        assertEquals(builtOver, block.isReplaceable(null, 0, 0, 0), kind);
    }

    @Test
    void theyAreMadeOfWhatTheirKindIs() {
        made(new LowKinds1710.Grass(), Material.vine, true);
        made(new LowKinds1710.Bush(), Material.vine, true);
        made(new LowKinds1710.Tall(), Material.plants, false);
        made(new LowKinds1710.Hook(), Material.circuits, false);
        made(new LowKinds1710.Repeater(), Material.circuits, false);
        made(new LowKinds1710.Wire(), Material.circuits, false);
        made(new LowKinds1710.Table(), Material.rock, false);
    }
}
