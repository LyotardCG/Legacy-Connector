package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class TileEntityCreationTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        TileEntityBridge.addMapping(PacketOnlyTile.class, "test:packet_only");
    }

    @Test
    void aDescriptionCreatesTheTileWithoutReadingAbsentSaveData() {
        PacketOnlyTile tile = assertInstanceOf(PacketOnlyTile.class, TileEntityBridge.create("test:packet_only"));
        assertEquals(7, tile.quantity);
        assertFalse(tile.readSave);
    }

    @Test
    void loadingStillReadsTheSavedState() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("id", "test:packet_only");
        tag.setInteger("quantity", 3);
        PacketOnlyTile tile = assertInstanceOf(PacketOnlyTile.class, TileEntityBridge.createAndLoad(tag));
        assertTrue(tile.readSave);
        assertEquals(3, tile.quantity);
    }

    @Test
    void anotherVersionsTileWithoutCapabilitiesIsStillATile() {
        var pos = net.minecraft.core.BlockPos.ZERO;
        var state = net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState();
        var hosting = new OtherVersionBlockEntity(pos, state);
        TileEntity view = TileEntityBridge.viewOf(hosting);
        assertNotNull(view);
        assertSame(hosting, view.mcc$host);
        assertNull(TileEntityBridge.viewOf(new net.minecraft.world.level.block.entity.BlockEntity(
                net.minecraft.world.level.block.entity.BlockEntityType.FURNACE, pos, state) {}));
    }

    private static final class OtherVersionBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity
            implements org.kylebeep.legacyconnector.core.crossversion.Hybrid.Outer {
        OtherVersionBlockEntity(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            super(net.minecraft.world.level.block.entity.BlockEntityType.FURNACE, pos, state);
        }

        @Override
        public org.kylebeep.legacyconnector.core.crossversion.Hybrid.Hosted mcc$hosted() {
            return null;
        }
    }

    private static class PacketOnlyTile extends TileEntity {
        int quantity = 7;
        boolean readSave;

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            readSave = true;
            quantity = tag.getInteger("quantity");
        }
    }
}
