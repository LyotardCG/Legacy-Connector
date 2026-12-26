package legacyconnector.vb1_7_3.net.minecraft.server;

import java.util.List;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.ServerPlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.network.packet.Packet;
import org.kylebeep.legacyconnector.vb1_7_3.EntityViewsB173;

/** Beta's {@code ServerConfigurationManager} over the running server's players. */
public class PlayerManager {
    private final MinecraftServer server;

    public PlayerManager(MinecraftServer server) { this.server = server; }

    private static net.minecraft.server.players.PlayerList live() {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.getPlayerList();
    }

    private static List<net.minecraft.server.level.ServerPlayer> connected() {
        var list = live();
        return list == null ? List.of() : list.getPlayers();
    }

    /** Beta's {@code playerEntities}: the players connected now. A mod only reads it. */
    public List<Object> players = new java.util.AbstractList<>() {
        @Override public int size() { return connected().size(); }
        @Override public Object get(int index) { return EntityViewsB173.wrap(connected().get(index)); }
    };

    /** Beta's {@code getPlayerEntity}: the connected player of that name, or null. */
    public ServerPlayerEntity getPlayer(String name) {
        for (var player : connected())
            if (player.getGameProfile().getName().equalsIgnoreCase(name)) return (ServerPlayerEntity) EntityViewsB173.wrap(player);
        return null;
    }

    /** Beta's {@code getPlayerList}: the names, with ", " between them. */
    public String getPlayerList() {
        return connected().stream().map(player -> player.getGameProfile().getName()).collect(java.util.stream.Collectors.joining(", "));
    }

    /** Beta's {@code isOp}. */
    public boolean isOperator(String name) {
        var list = live();
        if (list == null || name == null) return false;
        for (String operator : list.getOps().getUserList()) if (operator.equalsIgnoreCase(name.trim())) return true;
        for (var player : connected()) if (player.getGameProfile().getName().equalsIgnoreCase(name.trim())) return list.isOp(player.getGameProfile());
        return false;
    }

    /** Beta's {@code sendChatMessageToAllOps}: a chat line to the operators online. */
    public void broadcast(String message) {
        var list = live();
        if (list == null || message == null) return;
        for (var player : connected()) if (list.isOp(player.getGameProfile())) player.sendSystemMessage(net.minecraft.network.chat.Component.literal(message));
    }

    /** Beta's {@code sendChatMessageToPlayer}. */
    public void messagePlayer(String name, String message) {
        var player = getPlayer(name);
        if (player != null) player.sendMessage(message);
    }

    /** Beta's {@code sendPacketToAllPlayers}. */
    public void sendToAll(Packet packet) {
        for (Object player : List.copyOf(players)) ((ServerPlayerEntity) player).networkHandler.sendPacket(packet);
    }

    /** Beta's {@code sendPacketToAllPlayersInDimension}. */
    public void sendToDimension(Packet packet, int dimension) {
        for (Object object : List.copyOf(players)) {
            var player = (ServerPlayerEntity) object;
            if (player.dimensionId == dimension) player.networkHandler.sendPacket(packet);
        }
    }

    /** Beta's {@code sendPacketToPlayersAroundPoint}: nearer than {@code range} in that dimension. */
    public void sendToAround(double x, double y, double z, double range, int dimension, Packet packet) {
        sendToAround(null, x, y, z, range, dimension, packet);
    }

    public void sendToAround(legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity except, double x, double y, double z, double range, int dimension, Packet packet) {
        for (Object object : List.copyOf(players)) {
            var player = (ServerPlayerEntity) object;
            if (player == except || player.dimensionId != dimension) continue;
            double dx = x - player.x, dy = y - player.y, dz = z - player.z;
            if (dx * dx + dy * dy + dz * dz < range * range) player.networkHandler.sendPacket(packet);
        }
    }

    /** Beta's {@code sendPacketToPlayer}: false when no player of that name is connected. */
    public boolean sendPacket(String name, Packet packet) {
        var player = getPlayer(name);
        if (player == null) return false;
        player.networkHandler.sendPacket(packet);
        return true;
    }
}
