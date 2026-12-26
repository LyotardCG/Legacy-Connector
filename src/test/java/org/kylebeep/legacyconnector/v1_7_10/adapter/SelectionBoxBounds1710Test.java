package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** One block class with a full plant and a small pod, and its own selection box: each place is outlined by its own size, whichever was asked before. */
class SelectionBoxBounds1710Test {
    @BeforeAll static void start() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** A pod at every odd x. */
    private static final class Plants extends Block {
        Plants() {
            super(Material.plants);
        }

        @Override public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
            if ((x & 1) == 1) setBlockBounds(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F);
            else setBlockBounds(0, 0, 0, 1, 1, 1);
        }

        @Override public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
            return AxisAlignedBB.getBoundingBox(x + getBlockBoundsMinX(), y + getBlockBoundsMinY(), z + getBlockBoundsMinZ(),
                    x + getBlockBoundsMaxX(), y + getBlockBoundsMaxY(), z + getBlockBoundsMaxZ());
        }
    }

    @Test void aPlantIsNotOutlinedByThePodAskedBefore() {
        var plants = new Plants();
        assertEquals(0.5, width(plants, 5), 1e-6);
        assertEquals(1.0, width(plants, 4), 1e-6);
        assertEquals(0.5, width(plants, 5), 1e-6);
    }

    private static double width(Block block, int x) {
        var box = LegacyBlockCore.selectionBox(block, null, x, 64, 0);
        return box.maxX - box.minX;
    }
}
