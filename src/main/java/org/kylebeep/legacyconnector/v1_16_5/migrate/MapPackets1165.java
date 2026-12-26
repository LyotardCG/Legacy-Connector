package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.util.Collection;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.kylebeep.legacyconnector.v1_20_1.migrate.RemovedCalls1201;

/**
 * 1.16's empty map data packet filled by {@code read(buf)}: a mod's own packet wrapped one ({@code inner = new SMapDataPacket(); inner.read(buf);}
 * when it decoded, then {@code inner.getMapId()}, {@code inner.applyToMap(data)} and {@code inner.write(buf)}). 1.21.1's packet is a record, so it
 * cannot be filled: {@code new} gives a placeholder, {@code read} decodes the packet the buffer holds and keeps it as the placeholder's content, and
 * those calls answer it (forward/1.16.5/mc-calls.tsv). Reading and writing go through the packet's codec ({@code RemovedCalls1201}), with the
 * legacy read and write points other mods inject into ({@code LegacyMapPacket1201}): one path for every map packet. A placeholder handed to
 * vanilla code (sent, or handled by the client listener) still carries its empty values.
 */
public final class MapPackets1165 {
    private MapPackets1165() {}

    /** Placeholder -> the packet read into it (identity keys, weak: records compare by value). Absent value: not read yet. */
    private static final ConcurrentMap<ClientboundMapItemDataPacket, ClientboundMapItemDataPacket> READ =
            new com.google.common.collect.MapMaker().weakKeys().makeMap();

    /** Placeholders made and not read yet (identity, weak). */
    private static final ConcurrentMap<ClientboundMapItemDataPacket, Boolean> EMPTY = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    /** The {@code decorations} arrays handed to mods, by packet (identity, weak). */
    private static final ConcurrentMap<ClientboundMapItemDataPacket, MapDecoration[]> ICONS = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    /**
     * 1.16's {@code decorations} field, an array: always the same one for a packet, since a mod replaces its elements before {@code applyToMap} reads
     * them ({@link #applied}). Empty when the packet carries no icons (1.16's was never null).
     */
    public static MapDecoration[] decorations(ClientboundMapItemDataPacket packet) {
        return ICONS.computeIfAbsent(packet, p -> resolve(p).decorations().map(l -> l.toArray(new MapDecoration[0])).orElseGet(() -> new MapDecoration[0]));
    }

    /** What {@code applyToMap} gives the map: the array's elements when a mod asked for it, else the packet's own list. */
    public static java.util.Optional<java.util.List<MapDecoration>> applied(ClientboundMapItemDataPacket packet, java.util.Optional<java.util.List<MapDecoration>> own) {
        if (ICONS.isEmpty() || own.isEmpty()) return own;
        MapDecoration[] icons = ICONS.get(packet);
        return icons == null ? own : java.util.Optional.of(java.util.Arrays.asList(icons));
    }

    /**
     * {@code new SMapDataPacket()}: a placeholder through the constructor the old server constructor's legacy injections run on (map 0, no
     * decorations, no pixels), so it is complete if it is ever written.
     */
    public static ClientboundMapItemDataPacket empty() {
        ClientboundMapItemDataPacket packet = new ClientboundMapItemDataPacket(new MapId(0), (byte) 0, false, (Collection<MapDecoration>) null,
                (MapItemSavedData.MapPatch) null);
        EMPTY.put(packet, Boolean.TRUE);
        return packet;
    }

    /** True for a placeholder of {@link #empty()} (read or not). */
    static boolean placeholder(Object packet) {
        return packet instanceof ClientboundMapItemDataPacket p && (EMPTY.containsKey(p) || READ.containsKey(p));
    }

    /** {@code read(buf)} on a placeholder: the packet the buffer holds, decoded with the packet's codec, becomes its content. */
    static void read(ClientboundMapItemDataPacket placeholder, FriendlyByteBuf buf) {
        READ.put(placeholder, RemovedCalls1201.mapItemDataPacket(buf));
        EMPTY.remove(placeholder);
    }

    /** The packet a placeholder was read into, or the packet itself. */
    public static ClientboundMapItemDataPacket resolve(ClientboundMapItemDataPacket packet) {
        if (packet == null) return null;
        ClientboundMapItemDataPacket read = READ.get(packet);
        return read == null ? packet : read;
    }

    /** 1.16's {@code FilledMapItem.getMapId(stack)}: the stack's map id, 0 when it has none (1.20: an {@code Integer}, null when none). */
    public static int itemMapId(net.minecraft.world.item.ItemStack stack) {
        MapId id = stack == null ? null : stack.get(net.minecraft.core.component.DataComponents.MAP_ID);
        return id == null ? 0 : id.id();
    }

    /** {@code getMapId()} (1.16: an int). */
    public static int getMapId(ClientboundMapItemDataPacket packet) {
        return resolve(packet).mapId().id();
    }

    /** {@code applyToMap(data)}. */
    public static void applyToMap(ClientboundMapItemDataPacket packet, MapItemSavedData data) {
        resolve(packet).applyToMap(data);
    }

    /** {@code write(buf)}: the packet (a placeholder's content) through the packet's codec. */
    static void write(ClientboundMapItemDataPacket packet, FriendlyByteBuf buf) {
        RemovedCalls1201.write(resolve(packet), buf);
    }
}
