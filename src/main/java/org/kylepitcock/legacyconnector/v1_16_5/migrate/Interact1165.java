package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * 1.16's {@code CUseEntityPacket} as a base class and as an empty packet filled by {@code read(buf)}. 1.17 gave the packet private constructors, final
 * fields and private actions; the layer's access transformer opens the (entity id, sneaking, action) constructor, those fields, {@code write} and the
 * action classes, so a mod's own subclass ({@code super()}, {@code super(entity, hand, sneaking)}) and its {@code read}/{@code write} run on the 1.21.1
 * packet itself, in the same wire format. Factories for a plain {@code new} are in {@link Packets1165}.
 */
public final class Interact1165 {
    private Interact1165() {}

    /** 1.16's empty packet: entity 0, no action (set by {@code read}). */
    public static int noEntity() {
        return 0;
    }

    public static ServerboundInteractPacket.Action noAction() {
        return null;
    }

    public static int id(Entity entity) {
        return entity.getId();
    }

    public static ServerboundInteractPacket.Action interaction(InteractionHand hand) {
        return new ServerboundInteractPacket.InteractionAction(hand);
    }

    public static ServerboundInteractPacket.Action interactionAt(InteractionHand hand, Vec3 location) {
        return new ServerboundInteractPacket.InteractionAtLocationAction(hand, location);
    }

    public static ServerboundInteractPacket.Action attack() {
        return ServerboundInteractPacket.ATTACK_ACTION;
    }

    /** 1.16's {@code read(buf)}: the packet's fields from the wire, read by 1.21.1's own codec (same layout). */
    public static void read(ServerboundInteractPacket packet, FriendlyByteBuf buf) {
        ServerboundInteractPacket read = ServerboundInteractPacket.STREAM_CODEC.decode(buf);
        packet.entityId = read.entityId;
        packet.action = read.action;
        packet.usingSecondaryAction = read.usingSecondaryAction;
    }
}
