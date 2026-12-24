package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.List;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * {@code ServerScoreboard.startTrackingObjective} called by a 1.20.1 mod ({@code forward/1.20.1/mc-calls.tsv}). Both versions send every player
 * the objective's start packets (add objective, display slots, scores) without checking whether it is tracked already, so a mod that tracks
 * its objectives again on each data reload makes the client add an objective it has. 1.20.1's client logged the failed packet and kept the
 * display slots and scores that followed. 1.21.1's client disconnects on any packet that throws. For an objective that is tracked
 * already, the same packets go out without the add: the client ends in the state 1.20.1's had.
 */
public final class LegacyScoreboard1201 {
    private LegacyScoreboard1201() {}

    public static void startTrackingObjective(ServerScoreboard board, Objective objective) {
        if (objective == null || !board.trackedObjectives.contains(objective)) {
            board.startTrackingObjective(objective);
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        List<Packet<?>> packets = withoutAdd(board.getStartTrackingPackets(objective));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            for (Packet<?> packet : packets) player.connection.send(packet);
        }
    }

    /** The start packets without the one that adds the objective. */
    static List<Packet<?>> withoutAdd(List<Packet<?>> packets) {
        return packets.stream()
                .filter(p -> !(p instanceof ClientboundSetObjectivePacket set && set.getMethod() == ClientboundSetObjectivePacket.METHOD_ADD))
                .toList();
    }
}
