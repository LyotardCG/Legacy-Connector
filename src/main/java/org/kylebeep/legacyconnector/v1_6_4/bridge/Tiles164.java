package org.kylebeep.legacyconnector.v1_6_4.bridge;

import java.lang.invoke.MethodHandle;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_6_4.net.minecraft.network.INetworkManager;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet132TileEntityData;
import legacyconnector.v1_7_10.net.minecraft.client.network.NetHandlerPlayClient;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The client end of 1.6.4's tile entity description packet: the tile's own {@code onDataPacket(INetworkManager, Packet132TileEntityData)},
 * which the 1.7.10 shim's tile entity does not declare (its base method takes 1.7.10's packet), is found by reflection once per class.
 */
public final class Tiles164 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Network164");
    private static final Map<Class<?>, java.util.Optional<MethodHandle>> HANDLERS = new ConcurrentHashMap<>();

    private Tiles164() {}

    /** Hands the description to {@code tile}; false when the tile has no 1.6.4 handler (the caller then uses 1.7.10's). */
    public static boolean deliver(TileEntity tile, int x, int y, int z, int type, NBTTagCompound tag) {
        var found = HANDLERS.computeIfAbsent(tile.getClass(), Tiles164::find);
        if (found.isEmpty()) return false;
        try {
            org.kylebeep.legacyconnector.util.OwnMethods.invoke(found.get(), tile, Manager164.of(NetHandlerPlayClient.INSTANCE), new Packet132TileEntityData(x, y, z, type, tag));
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("{} failed to handle its update packet", tile.getClass().getName(), e);
        }
        return true;
    }

    private static java.util.Optional<MethodHandle> find(Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class && c != TileEntity.class; c = c.getSuperclass()) {
            MethodHandle m = org.kylebeep.legacyconnector.util.OwnMethods.own(c, "onDataPacket", INetworkManager.class, Packet132TileEntityData.class);
            if (m != null) return java.util.Optional.of(m);
        }
        return java.util.Optional.empty();
    }
}
