package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.List;
import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.phys.Vec3;

/**
 * Forge 36 (1.16.5) vanilla packets that 1.17-1.21 reshaped (stage A1 rows in {@code forward/1.16.5/mc-calls.tsv}, "packets (round 10, fork B)"):
 * built and read as 1.16 did, through the 1.21.1 packets that carry the same data.
 */
public final class Packets1165 {
    private Packets1165() {}

    /** {@code new ClientboundLightUpdatePacket(pos, lightEngine, trustEdges)}: the light of every section (1.20 dropped the trust-edges flag). */
    public static ClientboundLightUpdatePacket lightUpdate(ChunkPos pos, LevelLightEngine engine, boolean trustEdges) {
        return new ClientboundLightUpdatePacket(pos, engine, null, null);
    }

    /**
     * {@code new ClientboundContainerAckPacket(containerId, uid, accepted)}: 1.17 replaced the confirmation of each container click with state ids,
     * so a 1.21.1 client expects none. An empty bundle stands in: a packet the client accepts and that changes nothing.
     */
    public static ClientboundBundlePacket containerAck(int containerId, short uid, boolean accepted) {
        return new ClientboundBundlePacket(List.of());
    }

    /** {@code ServerboundClientInformationPacket.getLanguage()}. */
    public static String language(ServerboundClientInformationPacket packet) {
        return packet.information().language();
    }

    // ---- ClientboundMoveEntityPacket: 1.16's fixed-point position encoding (1/4096 of a block); 1.17+ keep it in VecDeltaCodec ---------------------

    public static long entityToPacket(double value) {
        return Math.round(value * 4096.0D);
    }

    public static double packetToEntity(long value) {
        return value / 4096.0D;
    }

    public static Vec3 packetToEntity(long x, long y, long z) {
        return new Vec3(x / 4096.0D, y / 4096.0D, z / 4096.0D);
    }

    /** The head rotation 1.19 added to {@code ClientboundAddEntityPacket}: 1.16's packet had none, the body's yaw stands in (what 1.16 clients showed). */
    public static double headRotation(float yRot) {
        return yRot;
    }

    // ---- ServerboundInteractPacket: 1.17 made its action private and builds the packet with factories ----------------------------------------------

    /** {@code new ServerboundInteractPacket(entity, hand, sneaking)}: an interaction with the entity. */
    public static ServerboundInteractPacket interact(Entity entity, InteractionHand hand, boolean sneaking) {
        return ServerboundInteractPacket.createInteractionPacket(entity, sneaking, hand);
    }

    /** {@code new ServerboundInteractPacket(entity, hand, location, sneaking)}: an interaction at a point of the entity. */
    public static ServerboundInteractPacket interactAt(Entity entity, InteractionHand hand, Vec3 location, boolean sneaking) {
        return ServerboundInteractPacket.createInteractionPacket(entity, sneaking, hand, location);
    }

    /** {@code new ServerboundInteractPacket(entity, sneaking)}: an attack. */
    public static ServerboundInteractPacket attack(Entity entity, boolean sneaking) {
        return ServerboundInteractPacket.createAttackPacket(entity, sneaking);
    }

    private static final class InteractValues implements ServerboundInteractPacket.Handler {
        InteractAction1165 action = InteractAction1165.ATTACK;
        InteractionHand hand;
        Vec3 location;

        @Override
        public void onInteraction(InteractionHand hand) {
            this.action = InteractAction1165.INTERACT;
            this.hand = hand;
        }

        @Override
        public void onInteraction(InteractionHand hand, Vec3 location) {
            this.action = InteractAction1165.INTERACT_AT;
            this.hand = hand;
            this.location = location;
        }

        @Override
        public void onAttack() {
            this.action = InteractAction1165.ATTACK;
        }
    }

    private static InteractValues values(ServerboundInteractPacket packet) {
        InteractValues v = new InteractValues();
        // an empty 1.16 packet (Interact1165: a mod's subclass before read) has no action yet; 1.16 answered null
        if (packet.action == null) {
            v.action = null;
            return v;
        }
        packet.dispatch(v);
        return v;
    }

    public static InteractAction1165 getAction(ServerboundInteractPacket packet) {
        return values(packet).action;
    }

    /** {@code getHand()}: null for an attack, as in 1.16. */
    public static InteractionHand getHand(ServerboundInteractPacket packet) {
        return values(packet).hand;
    }

    /** {@code getLocation()}: null unless the action is INTERACT_AT, as in 1.16. */
    public static Vec3 getLocation(ServerboundInteractPacket packet) {
        return values(packet).location;
    }

    /**
     * 1.16's {@code packet.read(buf)} / {@code packet.write(buf)} on the packet interface (1.20.5 moved reading and writing into each packet type's
     * stream codec): a packet class of a mod that declares the method runs its own; a vanilla packet is written with its {@code STREAM_CODEC}, and
     * read by decoding a copy whose fields fill this one (a record packet, whose fields are final, keeps its own values). 1.16 threw
     * {@code IOException}; a packet with neither is left as it is.
     */
    public static void read(net.minecraft.network.protocol.Packet<?> packet, net.minecraft.network.FriendlyByteBuf buf) {
        if (packet instanceof net.minecraft.network.protocol.game.ClientboundMapItemDataPacket map) {
            // the map packet is a record: an empty one of 1.16's is filled through MapPackets1165, a full one keeps its values
            if (MapPackets1165.placeholder(map)) MapPackets1165.read(map, buf);
            return;
        }
        java.lang.reflect.Method own = own(packet.getClass(), "read");
        if (own != null) {
            call(own, packet, buf);
            return;
        }
        net.minecraft.network.codec.StreamCodec<Object, Object> codec = codec(packet.getClass());
        if (codec == null || packet.getClass().isRecord()) return;
        Object copy = codec.decode(org.kylepitcock.legacyconnector.v1_20_1.migrate.MigrateContext.registryBuf(buf));
        for (Class<?> c = packet.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Field field : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
                try {
                    field.setAccessible(true);
                    field.set(packet, field.get(copy));
                } catch (ReflectiveOperationException | RuntimeException e) {
                    // a field the module system keeps closed stays as it was
                }
            }
        }
    }

    public static void write(net.minecraft.network.protocol.Packet<?> packet, net.minecraft.network.FriendlyByteBuf buf) {
        if (packet instanceof net.minecraft.network.protocol.game.ClientboundMapItemDataPacket map) {
            MapPackets1165.write(map, buf);
            return;
        }
        java.lang.reflect.Method own = own(packet.getClass(), "write");
        if (own != null) {
            call(own, packet, buf);
            return;
        }
        net.minecraft.network.codec.StreamCodec<Object, Object> codec = codec(packet.getClass());
        if (codec != null) codec.encode(org.kylepitcock.legacyconnector.v1_20_1.migrate.MigrateContext.registryBuf(buf), packet);
    }

    /** A public {@code name(FriendlyByteBuf)} a class outside the game declares (a mod's 1.16 packet keeps the method it implemented), or null. */
    private static java.lang.reflect.Method own(Class<?> type, String name) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            if (c.getName().startsWith("net.minecraft.") || c.getName().startsWith("net.neoforged.")) return null;
            try {
                java.lang.reflect.Method m = c.getDeclaredMethod(name, net.minecraft.network.FriendlyByteBuf.class);
                if (java.lang.reflect.Modifier.isStatic(m.getModifiers())) return null;
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException e) {
                // look further up
            }
        }
        return null;
    }

    private static void call(java.lang.reflect.Method m, Object packet, net.minecraft.network.FriendlyByteBuf buf) {
        try {
            m.invoke(packet, buf);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The packet class's (or its nearest superclass's) static {@code STREAM_CODEC}, or null. */
    @SuppressWarnings("unchecked")
    private static net.minecraft.network.codec.StreamCodec<Object, Object> codec(Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField("STREAM_CODEC");
                if (!java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                return f.get(null) instanceof net.minecraft.network.codec.StreamCodec<?, ?> codec ? (net.minecraft.network.codec.StreamCodec<Object, Object>) codec : null;
            } catch (NoSuchFieldException e) {
                // look further up
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }
}
