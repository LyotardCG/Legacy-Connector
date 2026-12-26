package legacyconnector.vb1_7_3.net.minecraft.server.network;

import legacyconnector.vb1_7_3.net.minecraft.entity.player.ServerPlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.network.packet.Packet;
import legacyconnector.vb1_7_3.net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import legacyconnector.vb1_7_3.net.minecraft.server.MinecraftServer;
import org.kylebeep.legacyconnector.vb1_7_3.PlayerViewB173;

/** Beta's {@code NetServerHandler} of one player: what a mod sends it goes over the native connection. */
public class ServerPlayNetworkHandler extends legacyconnector.vb1_7_3.net.minecraft.network.NetworkHandler
        implements legacyconnector.vb1_7_3.net.minecraft.server.command.CommandOutput {
    public final MinecraftServer server;
    public final ServerPlayerEntity player;

    public ServerPlayNetworkHandler(MinecraftServer server, ServerPlayerEntity player) {
        this.server = server;
        this.player = player;
    }

    private net.minecraft.server.level.ServerPlayer live() {
        return player.mcc$modern instanceof net.minecraft.server.level.ServerPlayer live && live.connection != null ? live : null;
    }

    @Override public boolean isServerSide() { return true; }

    /** Beta's {@code sendPacket}. The game's own packets have no counterpart here but the one mods make: an entity's speed. */
    public void sendPacket(Packet packet) {
        var live = live();
        if (live == null || packet == null) return;
        if (packet instanceof EntityVelocityUpdateS2CPacket velocity) live.connection.send(velocity.mcc$toModern());
        else org.kylebeep.legacyconnector.vb1_7_3.ModLoaderMpB173.toClient(live, packet);
    }

    /**
     * Beta's {@code teleportTo}: puts the player's feet there and tells the client. On Beta's server a player's {@code y} was at its feet; the
     * layer's players have it at the eyes on both sides, as Beta's client did, so a mod that sends a player to its own {@code y} means the eyes.
     */
    public void teleport(double x, double y, double z, float yaw, float pitch) {
        var live = live();
        if (live == null) return;
        live.connection.teleport(x, y == player.y ? y - player.standingEyeHeight : y, z, yaw, pitch);
        if (player instanceof PlayerViewB173 view) view.mcc$afterTravel(); // already moved: the callback's end does not move it again
    }

    /** Beta's {@code kickPlayer}. */
    public void disconnect(String reason) {
        var live = live();
        if (live != null) live.connection.disconnect(net.minecraft.network.chat.Component.literal(String.valueOf(reason)));
    }

    /** Beta's {@code log}: a chat line in grey. */
    @Override public void sendMessage(String message) { player.sendMessage("\u00a77" + message); }

    /** Beta's {@code getUsername}. */
    @Override public String getName() { return player.name; }
}
