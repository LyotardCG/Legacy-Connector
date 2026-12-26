package legacyconnector.v1_12_2.net.minecraft.network.play.client;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHandSide;

/** The client's language, view distance, chat and skin settings. */
public class CPacketClientSettings implements Packet<INetHandlerPlayServer> {
    private String lang;
    private int view;
    private EntityPlayer.EnumChatVisibility chatVisibility;
    private boolean enableColors;
    private int modelPartFlags;
    private EnumHandSide mainHand;

    public CPacketClientSettings() {
    }

    public CPacketClientSettings(String langIn, int viewIn, EntityPlayer.EnumChatVisibility chatVisibilityIn, boolean enableColorsIn, int modelPartFlagsIn,
            EnumHandSide mainHandIn) {
        lang = langIn;
        view = viewIn;
        chatVisibility = chatVisibilityIn;
        enableColors = enableColorsIn;
        modelPartFlags = modelPartFlagsIn;
        mainHand = mainHandIn;
    }

    /** The packet for the settings the game's client sent. */
    public static CPacketClientSettings mcc$of(net.minecraft.server.level.ClientInformation settings) {
        return new CPacketClientSettings(settings.language(), settings.viewDistance(), EntityPlayer.EnumChatVisibility.mcc$of(settings.chatVisibility()),
                settings.chatColors(), settings.modelCustomisation(), EnumHandSide.mcc$of(settings.mainHand()));
    }

    /** The modern settings this packet describes; the two 1.12.2 does not have are taken from the given ones. */
    public net.minecraft.server.level.ClientInformation mcc$settings(net.minecraft.server.level.ClientInformation others) {
        return new net.minecraft.server.level.ClientInformation(lang, view, chatVisibility.mcc$modern(), enableColors, modelPartFlags, mainHand.mcc$modern(),
                others.textFilteringEnabled(), others.allowsListing());
    }

    public String getLang() {
        return lang;
    }

    public EntityPlayer.EnumChatVisibility getChatVisibility() {
        return chatVisibility;
    }

    public boolean isColorsEnabled() {
        return enableColors;
    }

    public int getModelPartFlags() {
        return modelPartFlags;
    }

    public EnumHandSide getMainHand() {
        return mainHand;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        lang = buf.readString(16);
        view = buf.readByte();
        chatVisibility = buf.readEnumValue(EntityPlayer.EnumChatVisibility.class);
        enableColors = buf.readBoolean();
        modelPartFlags = buf.readUnsignedByte();
        mainHand = buf.readEnumValue(EnumHandSide.class);
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeString(lang);
        buf.writeByte(view);
        buf.writeEnumValue(chatVisibility);
        buf.writeBoolean(enableColors);
        buf.writeByte(modelPartFlags);
        buf.writeEnumValue(mainHand);
    }

    @Override
    public void processPacket(INetHandlerPlayServer handler) {
        handler.processClientSettings(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        return lang == null ? null
                : new net.minecraft.network.protocol.common.ServerboundClientInformationPacket(mcc$settings(org.kylebeep.legacyconnector.v1_12_2.bridge.PacketCodec1122.clientSettings()));
    }
}
