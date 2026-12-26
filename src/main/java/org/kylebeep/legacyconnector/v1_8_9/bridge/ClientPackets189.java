package org.kylebeep.legacyconnector.v1_8_9.bridge;

import com.mojang.authlib.GameProfile;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketPlayerListItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import org.kylebeep.legacyconnector.v1_12_2.client.Fields1122;

/** Packets of the server that a mod hands to the client's connection itself (a replay, a handler that calls super). */
public final class ClientPackets189 {
    private ClientPackets189() {
    }

    /** Runs the action on the client's thread, at once when this is it. */
    private static void onClient(Runnable action) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isSameThread()) action.run();
        else mc.execute(action);
    }

    /** Handles the modern packet a legacy one describes; one that describes none changes nothing. */
    @SuppressWarnings("unchecked")
    public static void handle(Packet<?> packet) {
        onClient(() -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            var described = packet.mcc$modern();
            if (connection == null || described == null) return;
            ((net.minecraft.network.protocol.Packet<ClientGamePacketListener>) described).handle(connection);
        });
    }

    /** 1.8 changed its map of players by the entries, whoever they were: they need not be players of this server. */
    @SuppressWarnings("unchecked")
    public static void listItem(SPacketPlayerListItem packet) {
        onClient(() -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection == null || packet.getAction() == null) return;
            var players = (Map<UUID, PlayerInfo>) Fields1122.get(ClientPacketListener.class, connection, "playerInfoMap");
            var listed = (Set<PlayerInfo>) Fields1122.get(ClientPacketListener.class, connection, "listedPlayers");
            if (players != null && listed != null) change(packet, players, listed);
        });
    }

    static void change(SPacketPlayerListItem packet, Map<UUID, PlayerInfo> players, Set<PlayerInfo> listed) {
        for (SPacketPlayerListItem.AddPlayerData entry : packet.getEntries()) {
            GameProfile profile = entry.getProfile();
            if (packet.getAction() == SPacketPlayerListItem.Action.REMOVE_PLAYER) {
                PlayerInfo gone = players.remove(profile.getId());
                if (gone != null) listed.remove(gone);
                continue;
            }
            if (packet.getAction() == SPacketPlayerListItem.Action.ADD_PLAYER) {
                PlayerInfo added = new PlayerInfo(profile, false);
                PlayerInfo before = players.put(profile.getId(), added);
                if (before != null) listed.remove(before);
                listed.add(added);
                name(added, entry);
            }
            PlayerInfo info = players.get(profile.getId());
            if (info == null) continue;
            switch (packet.getAction()) {
                case ADD_PLAYER -> {
                    mode(info, entry);
                    info.setLatency(entry.getPing());
                }
                case UPDATE_GAME_MODE -> mode(info, entry);
                case UPDATE_LATENCY -> info.setLatency(entry.getPing());
                case UPDATE_DISPLAY_NAME -> name(info, entry);
                default -> {
                }
            }
        }
    }

    private static void mode(PlayerInfo info, SPacketPlayerListItem.AddPlayerData entry) {
        if (entry.getGameMode() != null) info.setGameMode(entry.getGameMode().mcc$modern());
    }

    private static void name(PlayerInfo info, SPacketPlayerListItem.AddPlayerData entry) {
        info.setTabListDisplayName(entry.getDisplayName() == null ? null : entry.getDisplayName().mcc$modern());
    }
}
