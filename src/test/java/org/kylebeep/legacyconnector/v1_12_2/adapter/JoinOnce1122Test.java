package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.bridge.TileEntityBridge1122;

/** Every tile entity a host in the world takes over is told {@code onLoad} once, also when the host was told long before. */
class JoinOnce1122Test {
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
        final List<String> log = new ArrayList<>();

        @Override
        public void onLoad() {
            log.add("load");
        }

        @Override
        public void readFromNBT(NBTTagCompound compound) {
            super.readFromNBT(compound);
            log.add("read " + compound.getInteger("n"));
        }

        @Override
        public void invalidate() {
            super.invalidate();
            log.add("invalidate");
        }
    }

    private static final BlockPos AT = new BlockPos(3, 64, 5);

    private static Legacy1122BlockEntity host(TileEntity te) {
        Legacy1122BlockEntity host = new Legacy1122BlockEntity(AT, Blocks.STONE.defaultBlockState());
        host.mcc$setLegacy(te);
        return host;
    }

    @Test
    void toldWhenTheHostJoins() {
        Tile te = new Tile();
        Legacy1122BlockEntity host = host(te);
        assertEquals(List.of(), te.log);
        host.onLoad();
        host.legacy();
        assertEquals(List.of("load"), te.log);
    }

    @Test
    void aTileEntitySetLaterIsToldToo() {
        Tile first = new Tile();
        Tile second = new Tile();
        Legacy1122BlockEntity host = host(first);
        host.onLoad();
        host.mcc$setLegacy(second);
        host.mcc$setLegacy(second);
        assertEquals(List.of("load", "invalidate"), first.log);
        assertEquals(List.of("load"), second.log);
    }

    @Test
    void dataAfterTheJoinIsReadIntoTheSameTileEntity() {
        Tile te = new Tile();
        Legacy1122BlockEntity host = host(te);
        host.onLoad();
        CompoundTag tag = new CompoundTag();
        tag.putInt("n", 7);
        host.loadAdditional(tag, null);
        assertSame(te, host.mcc$legacyIfPresent());
        assertEquals(List.of("load", "read 7"), te.log);
        assertEquals(3, te.getPos().getX());
        assertEquals(64, te.getPos().getY());
    }

    @Test
    void joiningAgainTellsAgain() {
        Tile te = new Tile();
        Legacy1122BlockEntity host = host(te);
        host.onLoad();
        host.setRemoved();
        host.clearRemoved();
        host.onLoad();
        assertEquals(List.of("load", "invalidate", "load"), te.log);
    }
}
