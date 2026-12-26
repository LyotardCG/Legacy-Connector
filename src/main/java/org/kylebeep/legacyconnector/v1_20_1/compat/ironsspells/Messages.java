package org.kylebeep.legacyconnector.v1_20_1.compat.ironsspells;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Stands in for the mod's older {@code setup.Messages}: {@link PacketDistributor} with the message first. */
public class Messages {
    public static void sendToServer(Object message) {
        PacketDistributor.sendToServer(message);
    }

    public static void sendToPlayer(Object message, ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, message);
    }

    public static void sendToAllPlayers(Object message) {
        PacketDistributor.sendToAllPlayers(message);
    }

    public static void sendToPlayersTrackingEntity(Object message, Entity entity) {
        PacketDistributor.sendToPlayersTrackingEntity(entity, message);
    }

    public static void sendToPlayersTrackingEntity(Object message, Entity entity, boolean self) {
        if (self) PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, message);
        else PacketDistributor.sendToPlayersTrackingEntity(entity, message);
    }
}
