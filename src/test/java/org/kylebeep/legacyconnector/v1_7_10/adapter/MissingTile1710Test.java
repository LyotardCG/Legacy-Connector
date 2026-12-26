package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockAccessView;
import testmod1710.BlockWorld1710;

/** A block renderer meets a block that lost its tile entity: 1.7.10 made one at that moment, so the renderer never saw null. */
class MissingTile1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static final class Shell extends TileEntity {}

    private static final class Shells extends Block {
        World madeIn;
        final boolean tiles;

        Shells(boolean tiles) {
            super(Material.rock);
            this.tiles = tiles;
        }

        @Override
        public boolean hasTileEntity(int meta) {
            return tiles;
        }

        @Override
        public TileEntity createTileEntity(World world, int meta) {
            madeIn = world;
            return new Shell();
        }
    }

    private static TileEntity seen(Shells block, World world) throws ReflectiveOperationException {
        var host = (LegacyEntityHost) LegacyBlockCore.create(block);
        var modern = (net.minecraft.world.level.block.Block) host;
        // the holder's type is registered once a pack's blocks exist
        var type = org.kylebeep.legacyconnector.v1_7_10.bridge.TileEntityBridge.class.getDeclaredField("type");
        type.setAccessible(true);
        Object before = type.get(null);
        type.set(null, net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(LegacyBlockEntity::new, modern).build(null));
        try {
            return BlockAccessView.detached(host, new BlockPos(3, 64, -5), modern.defaultBlockState(), world);
        } finally {
            type.set(null, before);
        }
    }

    @Test
    void theRendererGetsATileOfTheBlock() throws ReflectiveOperationException {
        var world = new BlockWorld1710();
        var block = new Shells(true);
        var tile = seen(block, world);
        assertInstanceOf(Shell.class, tile);
        assertSame(world, block.madeIn);
        assertSame(world, tile.worldObj);
        assertEquals(3, tile.xCoord);
        assertEquals(64, tile.yCoord);
        assertEquals(-5, tile.zCoord);
    }

    @Test
    void aBlockWithoutOneHasNone() throws ReflectiveOperationException {
        assertNull(seen(new Shells(false), new BlockWorld1710()));
    }
}
