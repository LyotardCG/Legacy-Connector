package legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.internal;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** FML's network internals mods call directly: opening a mod's GUI for a player (as {@code EntityPlayer.openGui}). */
public class FMLNetworkHandler {
    public static final int READ_TIMEOUT = 30;
    public static final int LOGIN_TIMEOUT = 600;

    private FMLNetworkHandler() {
    }

    /** Opens the GUI itself, as in FML: {@code EntityPlayer.openGui} calls this, never the other way round (a coremod's replacement of that method ends here). */
    public static void openGui(EntityPlayer entityPlayer, Object mod, int modGuiId, World world, int x, int y, int z) {
        if (entityPlayer != null) org.kylebeep.legacyconnector.v1_12_2.entity.PlayerHooks1122.openGui(entityPlayer, mod, modGuiId, world, x, y, z);
    }

    /** The packet that spawns a mod entity on a client; null for an entity no mod registered, as in FML. */
    public static legacyconnector.v1_12_2.net.minecraft.network.Packet<?> getEntitySpawningPacket(legacyconnector.v1_12_2.net.minecraft.entity.Entity entity) {
        if (legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.EntityRegistry.instance().lookupModSpawn(entity.getClass(), false) == null) return null;
        return new SpawnPacket(entity);
    }

    private record SpawnPacket(legacyconnector.v1_12_2.net.minecraft.entity.Entity entity)
            implements legacyconnector.v1_12_2.net.minecraft.network.Packet<legacyconnector.v1_12_2.net.minecraft.network.INetHandler> {
        @Override
        public void readPacketData(legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer buf) {
        }

        @Override
        public void writePacketData(legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer buf) {
        }

        @Override
        public void processPacket(legacyconnector.v1_12_2.net.minecraft.network.INetHandler handler) {
        }

        @Override
        public net.minecraft.network.protocol.Packet<?> mcc$modern() {
            return org.kylebeep.legacyconnector.core.network.SpawnAgain.packet(entity.mcc$entity, null);
        }
    }
}
