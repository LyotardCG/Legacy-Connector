package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import java.util.UUID;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.world.BossInfo;

/** A boss bar appears, disappears or changes. */
public class SPacketUpdateBossInfo implements Packet<INetHandlerPlayClient> {
    private UUID uniqueId;
    private Operation operation;
    private ITextComponent name;
    private float percent;
    private BossInfo.Color color;
    private BossInfo.Overlay overlay;
    private boolean darkenSky;
    private boolean playEndBossMusic;
    private boolean createFog;

    public SPacketUpdateBossInfo() {
    }

    public SPacketUpdateBossInfo(Operation operationIn, BossInfo data) {
        operation = operationIn;
        uniqueId = data.getUniqueId();
        name = data.getName();
        percent = data.getPercent();
        color = data.getColor();
        overlay = data.getOverlay();
        darkenSky = data.shouldDarkenSky();
        playEndBossMusic = data.shouldPlayEndBossMusic();
        createFog = data.shouldCreateFog();
    }

    private void setFlags(int flags) {
        darkenSky = (flags & 1) != 0;
        playEndBossMusic = (flags & 2) != 0;
        createFog = (flags & 2) != 0;
    }

    /** 1.12.2 sends the music and the fog in one bit: a bar with either has both on the client. */
    private int getFlags() {
        return (darkenSky ? 1 : 0) | (playEndBossMusic || createFog ? 2 : 0);
    }

    public UUID getUniqueId() {
        return uniqueId;
    }

    public Operation getOperation() {
        return operation;
    }

    public ITextComponent getName() {
        return name;
    }

    public float getPercent() {
        return percent;
    }

    public BossInfo.Color getColor() {
        return color;
    }

    public BossInfo.Overlay getOverlay() {
        return overlay;
    }

    public boolean shouldDarkenSky() {
        return darkenSky;
    }

    public boolean shouldPlayEndBossMusic() {
        return playEndBossMusic;
    }

    public boolean shouldCreateFog() {
        return createFog;
    }

    public enum Operation {
        ADD, REMOVE, UPDATE_PCT, UPDATE_NAME, UPDATE_STYLE, UPDATE_PROPERTIES
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        uniqueId = buf.readUniqueId();
        operation = buf.readEnumValue(Operation.class);
        boolean all = operation == Operation.ADD;
        if (all || operation == Operation.UPDATE_NAME) name = buf.readTextComponent();
        if (all || operation == Operation.UPDATE_PCT) percent = buf.readFloat();
        if (all || operation == Operation.UPDATE_STYLE) {
            color = buf.readEnumValue(BossInfo.Color.class);
            overlay = buf.readEnumValue(BossInfo.Overlay.class);
        }
        if (all || operation == Operation.UPDATE_PROPERTIES) setFlags(buf.readUnsignedByte());
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeUniqueId(uniqueId);
        buf.writeEnumValue(operation);
        boolean all = operation == Operation.ADD;
        if (all || operation == Operation.UPDATE_NAME) buf.writeTextComponent(name);
        if (all || operation == Operation.UPDATE_PCT) buf.writeFloat(percent);
        if (all || operation == Operation.UPDATE_STYLE) {
            buf.writeEnumValue(color);
            buf.writeEnumValue(overlay);
        }
        if (all || operation == Operation.UPDATE_PROPERTIES) buf.writeByte(getFlags());
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
        handler.handleUpdateBossInfo(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        if (operation == null || uniqueId == null) return null;
        if (operation == Operation.REMOVE) return net.minecraft.network.protocol.game.ClientboundBossEventPacket.createRemovePacket(uniqueId);
        var bar = new net.minecraft.world.BossEvent(uniqueId, name == null ? net.minecraft.network.chat.Component.empty() : name.mcc$modern(),
                (color == null ? BossInfo.Color.PINK : color).mcc$modern(), (overlay == null ? BossInfo.Overlay.PROGRESS : overlay).mcc$modern()) {
        };
        bar.setProgress(percent);
        int flags = getFlags();
        bar.setDarkenScreen((flags & 1) != 0);
        bar.setPlayBossMusic((flags & 2) != 0);
        bar.setCreateWorldFog((flags & 2) != 0);
        return switch (operation) {
            case UPDATE_PCT -> net.minecraft.network.protocol.game.ClientboundBossEventPacket.createUpdateProgressPacket(bar);
            case UPDATE_NAME -> net.minecraft.network.protocol.game.ClientboundBossEventPacket.createUpdateNamePacket(bar);
            case UPDATE_STYLE -> net.minecraft.network.protocol.game.ClientboundBossEventPacket.createUpdateStylePacket(bar);
            case UPDATE_PROPERTIES -> net.minecraft.network.protocol.game.ClientboundBossEventPacket.createUpdatePropertiesPacket(bar);
            default -> net.minecraft.network.protocol.game.ClientboundBossEventPacket.createAddPacket(bar);
        };
    }
}
