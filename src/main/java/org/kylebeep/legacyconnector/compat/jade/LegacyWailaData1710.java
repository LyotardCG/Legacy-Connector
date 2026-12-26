package org.kylebeep.legacyconnector.compat.jade;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.compat.waila.WailaBridge;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockEntity;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

/**
 * Waila's synced tile data for 1.7.10 mods: the legacy NBT providers (machine progress, owner, ...) run on the server. A class of its own, registered by
 * {@link LegacyConnectorJadeCommonPlugin}: it names no client class, so a dedicated server can load it.
 */
final class LegacyWailaData1710 implements IServerDataProvider<BlockAccessor> {
    /** Key of the synced legacy NBT in Jade's server data. */
    static final String DATA_KEY = "mcc_waila_1710";
    private static final ResourceLocation BLOCK_DATA = new ResourceLocation("legacyconnector", "legacy_waila_block_data");

    @Override
    public void appendServerData(net.minecraft.nbt.CompoundTag data, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof LegacyBlockEntity be)) return;
        TileEntity te = be.legacy();
        if (te == null) return;
        Block block = BlockBridge.legacyBlock(accessor.getBlockState());
        try {
            NBTTagCompound tag = new NBTTagCompound();
            te.writeToNBT(tag);
            World world = World.mcc$wrap(accessor.getLevel());
            legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP player =
                    EntityBridge.wrap(accessor.getPlayer()) instanceof legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP p ? p : null;
            var pos = accessor.getPosition();
            for (var r : WailaBridge.INSTANCE.nbt) {
                if (!matches(r, block, te)) continue;
                NBTTagCompound out = r.provider().getNBTData(player, te, tag, world, pos.getX(), pos.getY(), pos.getZ());
                if (out != null) tag = out;
            }
            data.put(DATA_KEY, tag.mcc$modern());
        } catch (RuntimeException | LinkageError e) {
            // a broken legacy provider sends nothing
        }
    }

    // Jade 11 always asks: kept for the providers that call it
    public boolean shouldRequestData(BlockAccessor accessor) {
        if (WailaBridge.INSTANCE.nbt.isEmpty() || !(accessor.getBlockEntity() instanceof LegacyBlockEntity be)) return false;
        TileEntity te = be.legacy();
        Block block = BlockBridge.legacyBlock(accessor.getBlockState());
        for (var r : WailaBridge.INSTANCE.nbt) if (matches(r, block, te)) return true;
        return false;
    }

    @Override
    public ResourceLocation getUid() {
        return BLOCK_DATA;
    }

    static boolean matches(WailaBridge.Registration<?> r, Object block, Object te) {
        if (r.only() != null) return r.only() == block;
        return r.target() != null && (r.target().isInstance(block) || r.target().isInstance(te));
    }
}
