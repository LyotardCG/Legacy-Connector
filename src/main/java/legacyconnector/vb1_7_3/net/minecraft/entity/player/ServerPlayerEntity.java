package legacyconnector.vb1_7_3.net.minecraft.entity.player;

import legacyconnector.vb1_7_3.net.minecraft.server.MinecraftServer;
import legacyconnector.vb1_7_3.net.minecraft.server.network.ServerPlayNetworkHandler;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/**
 * Beta's {@code EntityPlayerMP}. It extends the client's player class, which Beta's did not: the layer hands one view of a player to a mod's
 * client build and server build alike, and each casts it to its own class.
 */
public abstract class ServerPlayerEntity extends ClientPlayerEntity {
    /** Beta's {@code playerNetServerHandler}; null for the client's own player. */
    public ServerPlayNetworkHandler networkHandler;
    /** Beta's {@code mcServer}. */
    public MinecraftServer server = MinecraftServer.mcc$instance();

    protected ServerPlayerEntity(World world) { super(world); }
}
