package org.kylepitcock.legacyconnector.v1_20_1.client;

import io.netty.buffer.Unpooled;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import legacyconnector.v1_20_1.net.minecraftforge.network.PlayMessages$SpawnEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import net.neoforged.neoforge.network.payload.AdvancedAddEntityPayload;
import org.kylepitcock.legacyconnector.v1_20_1.ClientSpawnFactories1201;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The client side of Forge's custom client factories ({@link ClientSpawnFactories1201}). Forge spawned such an entity from one message that carried the
 * position, rotation and motion together with the mod's extra spawn data; the factory built the entity from that message (it may read the extra data
 * itself), then Forge placed it, gave it the server's id and uuid, added it to the level, set its motion and handed the same buffer to
 * {@code readSpawnData}. NeoForge 1.21.1 sends the vanilla add packet and, for an entity with extra data, a payload after it in the same bundle; vanilla
 * would ask the type's own factory, which such types often do not have ({@code createNothing}), and drop the entity.
 * <p>
 * So the add packet of a type with a custom factory is held ({@link #hold}); its payload builds the entity through the factory with the payload's buffer
 * ({@link #payload}). NeoForge sends that payload as the packet right after the add packet in the entity's bundle and runs it at once (the bundle is
 * handled on the game thread); any other packet of the bundle, or the bundle's end, finds the entity without extra data, so the factory gets an empty
 * buffer ({@link #beforeBundled}, {@link #flush}) before the bundle goes on: the entity's synced data and equipment that follow, and a mod message
 * handled next (a camera view set to that entity), find it as they did in Forge. An add packet outside a bundle is spawned at the next client tick.
 */
public final class ClientSpawn1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Entities");
    private static final Map<Integer, ClientboundAddEntityPacket> HELD = new LinkedHashMap<>();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    private ClientSpawn1201() {}

    /** {@code ClientPacketListener.handleAddEntity}, on the game thread: true when the packet's type spawns through its custom factory (held here). */
    public static boolean hold(ClientboundAddEntityPacket packet) {
        if (ClientSpawnFactories1201.factory(packet.getType()) == null) return false;
        HELD.put(packet.getId(), packet);
        return true;
    }

    /** NeoForge's handler of the extra spawn data, on the game thread: true when the entity was held here and is now spawned with that data. */
    public static boolean payload(AdvancedAddEntityPayload payload, net.neoforged.neoforge.network.connection.ConnectionType connection) {
        ClientboundAddEntityPacket packet = HELD.remove(payload.entityId());
        if (packet == null) return false;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return true;
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(payload.customPayload()), level.registryAccess(), connection);
        try {
            spawn(level, packet, buf);
        } finally {
            buf.release();
        }
        return true;
    }

    /** Before each packet of a bundle: an entity still held when a packet other than its extra spawn data comes has none. */
    public static void beforeBundled(net.minecraft.network.protocol.Packet<?> packet) {
        if (HELD.isEmpty()) return;
        if (packet instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket custom
                && custom.payload() instanceof AdvancedAddEntityPayload data && HELD.containsKey(data.entityId())) return;
        flush();
    }

    /** The end of a bundle, and the client tick start: add packets whose entity has no extra spawn data. */
    public static void flush() {
        if (HELD.isEmpty()) return;
        ClientLevel level = Minecraft.getInstance().level;
        var packets = HELD.values().toArray(new ClientboundAddEntityPacket[0]);
        HELD.clear();
        if (level == null) return;
        for (ClientboundAddEntityPacket packet : packets) {
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(0), level.registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
            try {
                spawn(level, packet, buf);
            } finally {
                buf.release();
            }
        }
    }

    private static void spawn(ClientLevel level, ClientboundAddEntityPacket packet, FriendlyByteBuf data) {
        BiFunction<Object, Object, Object> factory = ClientSpawnFactories1201.factory(packet.getType());
        if (factory == null) return;
        Entity entity;
        try {
            entity = factory.apply(PlayMessages$SpawnEntity.of(packet, data), level) instanceof Entity e ? e : null;
            if (entity == null) return;
            double x = packet.getX(), y = packet.getY(), z = packet.getZ();
            entity.syncPacketPositionCodec(x, y, z);
            entity.absMoveTo(x, y, z, packet.getYRot(), packet.getXRot());
            entity.setYHeadRot(packet.getYHeadRot());
            entity.setYBodyRot(packet.getYHeadRot());
            entity.setId(packet.getId());
            entity.setUUID(packet.getUUID());
            level.addEntity(entity);
            entity.lerpMotion(packet.getXa(), packet.getYa(), packet.getZa());
            if (entity instanceof IEntityWithComplexSpawn complex && data instanceof RegistryFriendlyByteBuf registry) complex.readSpawnData(registry);
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(String.valueOf(packet.getType()))) {
                LOG.error("Legacy Connector: the client factory of {} failed; such entities are not shown", packet.getType(), e);
            }
        }
    }
}
