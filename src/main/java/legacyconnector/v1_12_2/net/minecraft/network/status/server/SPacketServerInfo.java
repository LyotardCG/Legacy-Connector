package legacyconnector.v1_12_2.net.minecraft.network.status.server;

import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.ServerStatusResponse;
import legacyconnector.v1_12_2.net.minecraft.network.status.INetHandlerStatusClient;

/** The server-list reply packet (the modern status response; mods also use its shared {@code GSON} to parse JSON). */
public class SPacketServerInfo implements Packet<INetHandlerStatusClient> {
    public static final com.google.gson.Gson GSON = new com.google.gson.GsonBuilder()
            .registerTypeAdapter(ServerStatusResponse.Version.class, new ServerStatusResponse.Version.Serializer())
            .registerTypeAdapter(ServerStatusResponse.Players.class, new ServerStatusResponse.Players.Serializer())
            .registerTypeAdapter(ServerStatusResponse.class, new ServerStatusResponse.Serializer()).create();
    private ServerStatusResponse response;
    /** The modern status this reply carries (players, version, description), or null. */
    private Object mcc$status;

    public SPacketServerInfo() {
    }

    public SPacketServerInfo(ServerStatusResponse responseIn) {
        this.response = responseIn;
    }

    /** The reply carrying a modern server status. */
    public static SPacketServerInfo mcc$of(Object modernStatus) {
        SPacketServerInfo p = new SPacketServerInfo();
        p.mcc$status = modernStatus;
        return p;
    }

    /** The modern server status of this reply ({@code net.minecraft.network.protocol.status.ServerStatus}), or null. */
    public Object mcc$status() {
        return response != null ? response.mcc$modern() : mcc$status;
    }

    public ServerStatusResponse getResponse() {
        if (response == null && mcc$status instanceof net.minecraft.network.protocol.status.ServerStatus status) response = ServerStatusResponse.mcc$of(status);
        return response;
    }

    @Override
    public void readPacketData(PacketBuffer buf) {
        response = GSON.fromJson(buf.readString(32767), ServerStatusResponse.class);
    }

    @Override
    public void writePacketData(PacketBuffer buf) {
        buf.writeString(getResponse().getJson());
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        return mcc$status() instanceof net.minecraft.network.protocol.status.ServerStatus status ? new net.minecraft.network.protocol.status.ClientboundStatusResponsePacket(status) : null;
    }

    @Override
    public void processPacket(INetHandlerStatusClient handler) {
        handler.handleServerInfo(this);
    }
}
