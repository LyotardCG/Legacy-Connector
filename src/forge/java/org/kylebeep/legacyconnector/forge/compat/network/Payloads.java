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

    /** Whether the other end of {@code connection} has the layer's channel. */
    public static boolean present(net.minecraft.network.Connection connection) {
        return connection != null && CHANNEL.isRemotePresent(connection);
    }
}
