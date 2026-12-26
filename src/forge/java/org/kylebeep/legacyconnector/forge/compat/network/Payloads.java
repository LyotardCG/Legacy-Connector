package org.kylebeep.legacyconnector.forge.compat.network;

import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** The single Forge channel that carries the layer's payloads (NeoForge's registrar on Forge 1.20.1). */
public final class Payloads {
    private static final String VERSION = "1";
    // optional on both ends: vanilla clients and servers without the layer can still connect
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("legacyconnector", "legacy"),
            () -> VERSION, NetworkRegistry.acceptMissingOr(VERSION), NetworkRegistry.acceptMissingOr(VERSION));
    private static int next;

    private Payloads() {}

    public static synchronized <T extends CustomPacketPayload> void register(Class<T> type, BiConsumer<T, FriendlyByteBuf> encode,
            Function<FriendlyByteBuf, T> decode, BiConsumer<T, IPayloadContext> handler) {
        CHANNEL.registerMessage(next++, type, encode, decode, (payload, ctx) -> {
            handler.accept(payload, new IPayloadContext(ctx.get()));
            ctx.get().setPacketHandled(true);
        });
    }

    /** A message for the client in the login handshake, which waits for no answer; {@code make} is told whether the client is in the same game. */
    public static synchronized <T> void login(Class<T> type, BiConsumer<T, FriendlyByteBuf> encode, Function<FriendlyByteBuf, T> decode,
            Function<Boolean, java.util.List<org.apache.commons.lang3.tuple.Pair<String, T>>> make, BiConsumer<T, net.minecraft.network.Connection> handler) {
        CHANNEL.messageBuilder(type, next++, net.minecraftforge.network.NetworkDirection.LOGIN_TO_CLIENT).encoder(encode).decoder(decode)
                .buildLoginPacketList(make).noResponse().consumerNetworkThread((payload, ctx) -> {
                    handler.accept(payload, ctx.get().getNetworkManager());
                    ctx.get().setPacketHandled(true);
                }).add();
    }

    /** Whether the other end of {@code connection} has the layer's channel. */
    public static boolean present(net.minecraft.network.Connection connection) {
        return connection != null && CHANNEL.isRemotePresent(connection);
    }

    /** Whether the player's client has the layer's channel. */
    public static boolean reaches(net.minecraft.server.network.ServerGamePacketListenerImpl player) {
        return present(player.connection);
    }
}
