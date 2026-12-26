package org.kylebeep.legacyconnector.forge.compat.network;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

/** NeoForge 1.21's {@code PacketDistributor} static senders over Forge's {@link Payloads#CHANNEL}. */
public final class PacketDistributor {
    private PacketDistributor() {}

    private static net.minecraftforge.network.simple.SimpleChannel ch() {
        return Payloads.CHANNEL;
    }

    public static void sendToServer(CustomPacketPayload payload) {
        ch().sendToServer(payload);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ch().send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), payload);
    }

    public static void sendToAllPlayers(CustomPacketPayload payload) {
        ch().send(net.minecraftforge.network.PacketDistributor.ALL.noArg(), payload);
    }

    public static void sendToPlayersInDimension(ServerLevel level, CustomPacketPayload payload) {
        ch().send(net.minecraftforge.network.PacketDistributor.DIMENSION.with(level::dimension), payload);
    }

    public static void sendToPlayersNear(ServerLevel level, @Nullable ServerPlayer excluded, double x, double y, double z, double radius,
            CustomPacketPayload payload) {
        ch().send(net.minecraftforge.network.PacketDistributor.NEAR.with(
                net.minecraftforge.network.PacketDistributor.TargetPoint.p(x, y, z, radius, level.dimension())), payload);
        // shortcut: Forge's NEAR target cannot exclude a player, so the excluded one gets it too
    }

    public static void sendToPlayersTrackingChunk(ServerLevel level, ChunkPos pos, CustomPacketPayload payload) {
        ch().send(net.minecraftforge.network.PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunk(pos.x, pos.z)), payload);
    }

    public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload payload) {
        ch().send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY.with(() -> entity), payload);
    }

    public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload) {
        ch().send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), payload);
    }
}
