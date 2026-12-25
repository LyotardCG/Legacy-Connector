package org.kylepitcock.legacyconnector.compat.jade;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.compat.waila.WailaBridge;
import org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyBlockEntity;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.BlockBridge;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.EntityBridge;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * The Jade plugin of the Waila (1.7.10, 1.12.2) and The One Probe bridges. It names no client class, so a dedicated server loads it and runs
 * the data providers; the tooltips are in {@link LegacyConnectorJadePlugin}, touched only by a client.
 */
@WailaPlugin
public final class LegacyConnectorJadeCommonPlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        LegacyJade1122.registerCommon(registration);
        registration.registerBlockDataProvider(new BlockData(), net.minecraft.world.level.block.entity.BlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        new LegacyConnectorJadePlugin().registerClient(registration);
    }

    static final String DATA_KEY = "mcc_waila_1710";
    private static final ResourceLocation BLOCK_DATA = new ResourceLocation("legacyconnector", "legacy_waila_block_data");

    /** Waila's synced tile data: the legacy NBT providers (machine progress, owner, ...) run on the server. */
    private static final class BlockData implements snownee.jade.api.IServerDataProvider<BlockAccessor> {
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

        // Jade 11 has no shouldRequestData (it always asks): kept for the providers that call it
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
    }

    static boolean matches(WailaBridge.Registration<?> r, Object block, Object te) {
        if (r.only() != null) return r.only() == block;
        return r.target() != null && (r.target().isInstance(block) || r.target().isInstance(te));
    }
}
