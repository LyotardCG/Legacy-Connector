package legacyconnector.v1_6_4.cpw.mods.fml.common.network;

import org.kylebeep.legacyconnector.v1_6_4.bridge.Network164;

/** FML 1.6's network handler, as far as mods use it: the singleton and the lookup of a mod's network record. */
public final class FMLNetworkHandler {
    private static final FMLNetworkHandler INSTANCE = new FMLNetworkHandler();

    private FMLNetworkHandler() {}

    public static FMLNetworkHandler instance() {
        return INSTANCE;
    }

    /** {@code FMLNetworkHandler.openGui(player, mod, modGuiId, world, x, y, z)}: asks the mod's {@code IGuiHandler} for the GUI and opens it for the player. */
    public static void openGui(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, Object mod, int modGuiId,
            legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        if (player != null) legacyconnector.v1_7_10.cpw.mods.fml.common.network.internal.FMLNetworkHandler.openGui(player, mod, modGuiId, world, x, y, z);
    }

    /** The packet that spawns a mod entity on a client, or null for an entity no mod registered. */
    public static legacyconnector.v1_7_10.net.minecraft.network.Packet getEntitySpawningPacket(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity) {
        return legacyconnector.v1_7_10.cpw.mods.fml.common.network.internal.FMLNetworkHandler.getEntitySpawningPacket(entity);
    }

    /** The network record of a mod (given its instance or its id), or null when it is not a legacy mod. */
    public NetworkModHandler findNetworkModHandler(Object mod) {
        int id = Network164.networkId(mod);
        return id < 0 ? null : new NetworkModHandler(id, Network164.tinyHandler(mod), Network164.annotation(mod));
    }
}
