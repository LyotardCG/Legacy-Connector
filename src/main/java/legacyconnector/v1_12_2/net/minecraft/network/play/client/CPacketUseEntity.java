package legacyconnector.v1_12_2.net.minecraft.network.play.client;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** The player attacks or uses an entity. */
public class CPacketUseEntity implements Packet<INetHandlerPlayServer> {
    private int entityId;
    private Action action;
    private Vec3d hitVec;
    private EnumHand hand;

    public CPacketUseEntity() {
    }

    public CPacketUseEntity(Entity entityIn) {
        entityId = entityIn.getEntityId();
        action = Action.ATTACK;
    }

    public CPacketUseEntity(Entity entityIn, EnumHand handIn) {
        entityId = entityIn.getEntityId();
        action = Action.INTERACT;
        hand = handIn;
    }

    public CPacketUseEntity(Entity entityIn, EnumHand handIn, Vec3d hitVecIn) {
        entityId = entityIn.getEntityId();
        action = Action.INTERACT_AT;
        hand = handIn;
        hitVec = hitVecIn;
    }

    /** 1.8, which had one hand. */
    public CPacketUseEntity(Entity entityIn, Action actionIn) {
        entityId = entityIn.getEntityId();
        action = actionIn;
        hand = EnumHand.MAIN_HAND;
    }

    /** 1.8, which had one hand. */
    public CPacketUseEntity(Entity entityIn, Vec3d hitVecIn) {
        this(entityIn, EnumHand.MAIN_HAND, hitVecIn);
    }

    public Entity getEntityFromWorld(World worldIn) {
        return worldIn.getEntityByID(entityId);
    }

    public Action getAction() {
        return action;
    }

    public EnumHand getHand() {
        return hand;
    }

    public Vec3d getHitVec() {
        return hitVec;
    }

    public enum Action {
        INTERACT, ATTACK, INTERACT_AT
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        entityId = buf.readVarInt();
        action = buf.readEnumValue(Action.class);
        if (action == Action.INTERACT_AT) hitVec = new Vec3d(buf.readFloat(), buf.readFloat(), buf.readFloat());
        if (action != Action.ATTACK) hand = buf.readEnumValue(EnumHand.class);
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeVarInt(entityId);
        buf.writeEnumValue(action);
        if (action == Action.INTERACT_AT) {
            buf.writeFloat((float) hitVec.x);
            buf.writeFloat((float) hitVec.y);
            buf.writeFloat((float) hitVec.z);
        }
        if (action != Action.ATTACK) buf.writeEnumValue(hand);
    }

    @Override
    public void processPacket(INetHandlerPlayServer handler) {
        handler.processUseEntity(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        // 1.12.2 told the server about sneaking in a packet of its own; the modern one repeats it
        return mcc$modern(org.kylebeep.legacyconnector.v1_12_2.bridge.PacketCodec1122.sneaking());
    }

    public net.minecraft.network.protocol.game.ServerboundInteractPacket mcc$modern(boolean sneaking) {
        if (action == null) return null;
        var use = switch (action) {
            case ATTACK -> net.minecraft.network.protocol.game.ServerboundInteractPacket.ATTACK_ACTION;
            case INTERACT -> new net.minecraft.network.protocol.game.ServerboundInteractPacket.InteractionAction(hand.mcc$modern());
            case INTERACT_AT -> new net.minecraft.network.protocol.game.ServerboundInteractPacket.InteractionAtLocationAction(hand.mcc$modern(),
                    new net.minecraft.world.phys.Vec3(hitVec.x, hitVec.y, hitVec.z));
        };
        return new net.minecraft.network.protocol.game.ServerboundInteractPacket(entityId, sneaking, use);
    }
}
