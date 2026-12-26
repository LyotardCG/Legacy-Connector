package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.bridge.TileEntityBridge1122;

/** 1.12.2 told a tile entity {@code onChunkUnload} when its chunk went, and {@code invalidate} only when the tile entity itself was taken out. */
class ChunkUnload1122Test {
    private static java.lang.reflect.Field type;
    private static Object before;

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        ((net.minecraft.core.MappedRegistry<?>) net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE).unfreeze();
        type = TileEntityBridge1122.class.getDeclaredField("type");
        type.setAccessible(true);
        before = type.get(null);
        type.set(null, BlockEntityType.Builder.of(Legacy1122BlockEntity::new, Blocks.STONE).build(null));
    }

    @AfterAll
    static void putBack() throws Exception {
        type.set(null, before);
    }

    private static class Tile extends TileEntity {
        int unloaded;
        int invalidated;

        @Override
        public void onChunkUnload() {
            unloaded++;
        }

        @Override
        public void invalidate() {
            super.invalidate();
            invalidated++;
        }
    }

    private static Legacy1122BlockEntity host(TileEntity te) {
        Legacy1122BlockEntity host = new Legacy1122BlockEntity(BlockPos.ZERO, Blocks.STONE.defaultBlockState());
        host.mcc$setLegacy(te);
        return host;
    }

    @Test
    void anUnloadedChunkDoesNotInvalidateItsTileEntities() {
        Tile te = new Tile();
        Legacy1122BlockEntity host = host(te);
        host.onChunkUnloaded();
        host.setRemoved();
        assertEquals(1, te.unloaded);
        assertEquals(0, te.invalidated);
        assertFalse(te.isInvalid());
        assertTrue(host.isRemoved());
    }

    @Test
    void aTileEntityTakenOutIsInvalidated() {
        Tile te = new Tile();
        host(te).setRemoved();
        assertEquals(0, te.unloaded);
        assertEquals(1, te.invalidated);
        assertTrue(te.isInvalid());
    }
}
