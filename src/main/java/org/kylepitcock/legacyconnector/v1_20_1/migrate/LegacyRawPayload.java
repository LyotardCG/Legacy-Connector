package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.event.RegisterPayloadHandlersEvent;
import net.minecraftforge.network.handling.IPayloadContext;

/**
 * A 1.20.1 custom payload packet's content on a channel that no 1.20.1 channel object of this game owns: a channel id and raw bytes
 * ({@code new ClientboundCustomPayloadPacket(id, buf)}). The bytes of a channel that a {@code SimpleChannel} or {@code EventNetworkChannel} owns become that
 * channel's own payload instead ({@code RawChannels.fromWire}, see {@code FacadeCompat.newClientboundPayload}), so its receiver gets them.
 * <p>
 * NeoForge 1.21.1 refuses to send a payload of a type the other side did not register ("Payload ... may not be sent"), which Forge 1.20.1 did not check, so such
 * a payload travels inside one envelope type of this layer ({@link #TYPE}, registered optional in both phases): sending never throws. Forge delivered a payload
 * of an unknown channel to nobody but the vanilla handler (which ignored it); here it arrives and is dropped with one log line per channel.
 */
public record LegacyRawPayload(ResourceLocation id, byte[] data) implements CustomPacketPayload {
    public static final Type<LegacyRawPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("legacyconnector", "legacy_raw_payload"));

    /** Channel id, then the bytes as they are (no length prefix: the rest of the packet). */
    public static final StreamCodec<FriendlyByteBuf, LegacyRawPayload> CODEC = StreamCodec.of((buf, payload) -> {
        buf.writeResourceLocation(payload.id());
        buf.writeBytes(payload.data());
    }, buf -> {
        ResourceLocation id = buf.readResourceLocation();
        byte[] bytes = new byte[buf.readableBytes()];
        buf.readBytes(bytes);
        return new LegacyRawPayload(id, bytes);
    });

    private static final Set<ResourceLocation> REPORTED = ConcurrentHashMap.newKeySet();

    @Override
    public Type<LegacyRawPayload> type() {
        return TYPE;
    }

    /** Called by the runtime on {@link RegisterPayloadHandlersEvent}. */
    public static void register(RegisterPayloadHandlersEvent event) {
        // play only: no legacyconnector payload in the configuration phase (SilentFailureChecks "network phases")
        event.registrar("1").optional().playBidirectional(TYPE, CODEC, LegacyRawPayload::handle);
    }

    private static void handle(LegacyRawPayload payload, IPayloadContext context) {
        if (REPORTED.add(payload.id())) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector").info("A 1.20.1 mod sent raw packets on channel {}, which no 1.20.1 channel of this side handles: dropped"
                    + " (Forge 1.20.1 ignored them too)", payload.id());
        }
    }
}
