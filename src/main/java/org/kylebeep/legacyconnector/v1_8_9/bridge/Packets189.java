package org.kylebeep.legacyconnector.v1_8_9.bridge;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.network.ServerStatusResponse;
import legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketKeepAlive;
import legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketUpdateSign;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketEntityEquipment;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketEntityMetadata;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketEntityTeleport;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketKeepAlive;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketSpawnMob;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketSpawnObject;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketSpawnPlayer;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketWindowItems;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;

/** Packet getters whose answer had another type in 1.8 ({@code forward/1.8.9/member-manual.tsv}). Positions were whole numbers, 32 to a block. */
public final class Packets189 {
    private Packets189() {}

    private static int fixed(double position) {
        return net.minecraft.util.Mth.floor(position * 32.0D);
    }

    public static int teleportX(SPacketEntityTeleport p) {
        return fixed(p.getX());
    }

    public static int teleportY(SPacketEntityTeleport p) {
        return fixed(p.getY());
    }

    public static int teleportZ(SPacketEntityTeleport p) {
        return fixed(p.getZ());
    }

    public static int mobX(SPacketSpawnMob p) {
        return fixed(p.getX());
    }

    public static int mobY(SPacketSpawnMob p) {
        return fixed(p.getY());
    }

    public static int mobZ(SPacketSpawnMob p) {
        return fixed(p.getZ());
    }

    public static int playerX(SPacketSpawnPlayer p) {
        return fixed(p.getX());
    }

    public static int playerY(SPacketSpawnPlayer p) {
        return fixed(p.getY());
    }

    public static int playerZ(SPacketSpawnPlayer p) {
        return fixed(p.getZ());
    }

    public static int objectX(SPacketSpawnObject p) {
        return fixed(p.getX());
    }

    public static int objectY(SPacketSpawnObject p) {
        return fixed(p.getY());
    }

    public static int objectZ(SPacketSpawnObject p) {
        return fixed(p.getZ());
    }

    /** 0 held, 1 feet to 4 head. */
    public static int equipmentSlot(SPacketEntityEquipment p) {
        return p.getEquipmentSlot() == null ? 0 : Redirects189.slotIndexOf(p.getEquipmentSlot());
    }

    public static ITextComponent[] signLines(CPacketUpdateSign p) {
        return p.mcc$components();
    }

    /** The key was an int until 1.12.1. A key that does not fit (the server's own are times in milliseconds) is cut to its low half, which still tells two apart. */
    public static int keepAliveId(SPacketKeepAlive p) {
        return (int) p.getId();
    }

    public static int keepAliveKey(CPacketKeepAlive p) {
        return (int) p.getKey();
    }

    /** 1.8's {@code DataWatcher.WatchableObject}s instead of 1.9's data entries. */
    public static List<?> watched(SPacketSpawnMob p) {
        return p.mcc$watched();
    }

    public static List<?> watched(SPacketSpawnPlayer p) {
        return p.mcc$watched();
    }

    public static List<?> watched(SPacketEntityMetadata p) {
        return p.mcc$watched();
    }

    /** The packet's stacks as an array, null for an empty slot: always the same array, and what a mod puts into it is what the packet holds. */
    public static ItemStack[] itemStacks(SPacketWindowItems p) {
        return p.mcc$array();
    }

    public static ServerStatusResponse.PlayerCountData players(ServerStatusResponse r) {
        return ServerStatusResponse.PlayerCountData.mcc$of(r.getPlayers());
    }

    public static ServerStatusResponse.MinecraftProtocolVersionIdentifier version(ServerStatusResponse r) {
        return ServerStatusResponse.MinecraftProtocolVersionIdentifier.mcc$of(r.getVersion());
    }
}
