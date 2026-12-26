package org.kylebeep.legacyconnector.v1_12_2.entity;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_12_2.net.minecraft.stats.StatisticsManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.StatsCounter;
import org.kylebeep.legacyconnector.forge.compat.network.PacketDistributor;
import org.kylebeep.legacyconnector.core.network.LegacyNetwork;
import org.kylebeep.legacyconnector.core.network.LegacyPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The part of 1.12.2's SPacketStatistics that carried mods' own statistics. The server keeps those on the player ({@link StatisticsManager}), so the
 * game's statistics packet does not hold them and a mod's screen read 0 for each on the client. They follow the game's packet, which goes out when
 * a client asks for the statistics; the client keeps them with its modern counter, which it hands on to the next player object after a respawn.
 */
public final class ModStats1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Stats1122");
    private static final String FAMILY = "stats-1.12.2";
    private static final Map<StatsCounter, Map<String, Integer>> CLIENT = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean installed;

    private ModStats1122() {}

    public static synchronized void install() {
        if (installed) return;
        installed = true;
        LegacyNetwork.registerReceiver(FAMILY, (payload, context) -> {
            if (context.flow() != net.minecraft.network.protocol.PacketFlow.CLIENTBOUND) return;
            byte[] data = payload.data();
            context.enqueueWork(() -> {
                StatsCounter counter = Client.stats(context.player());
                if (counter != null) received(counter, data);
            });
        });
    }

    /** The values of mods' own statistics by id that belong to a modern counter without a known player (the client's). */
    public static Map<String, Integer> of(StatsCounter counter) {
        return CLIENT.computeIfAbsent(counter, c -> new ConcurrentHashMap<>());
    }

    /** The game sent the player its statistics: mods' own follow. */
    public static void sent(ServerPlayer player) {
        if (!installed || player == null || player.connection == null || !org.kylebeep.legacyconnector.forge.compat.network.Payloads.reaches(player.connection)) return;
        Map<String, Integer> values = StatisticsManager.mcc$recorded(player);
        if (values.isEmpty()) return;
        try {
            PacketDistributor.sendToPlayer(player, new LegacyPayload(FAMILY, "", 0, encode(values)));
        } catch (IOException e) {
            LOG.debug("Could not encode the mod statistics of {}: {}", player, e.toString());
        }
    }

    static byte[] encode(Map<String, Integer> values) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(values.size());
        for (var e : values.entrySet()) {
            out.writeUTF(e.getKey());
            out.writeInt(e.getValue());
        }
        return bytes.toByteArray();
    }

    static Map<String, Integer> decode(byte[] data) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
        Map<String, Integer> out = new LinkedHashMap<>();
        for (int n = in.readInt(); n > 0; n--) out.put(in.readUTF(), in.readInt());
        return out;
    }

    static void received(StatsCounter counter, byte[] data) {
        try {
            of(counter).putAll(decode(data));
        } catch (IOException e) {
            LOG.debug("Dropping a malformed update of mod statistics: {}", e.toString());
        }
    }

    /** Loaded on a client only. */
    private static final class Client {
        static StatsCounter stats(net.minecraft.world.entity.player.Player player) {
            return player instanceof net.minecraft.client.player.LocalPlayer local ? local.getStats() : null;
        }
    }
}
