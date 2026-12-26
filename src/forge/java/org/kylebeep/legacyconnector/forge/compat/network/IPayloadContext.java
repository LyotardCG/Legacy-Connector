package org.kylebeep.legacyconnector.forge.compat.network;

import java.util.concurrent.CompletableFuture;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;

/** NeoForge's payload handler context over Forge's {@link NetworkEvent.Context}. */
public final class IPayloadContext {
    private final NetworkEvent.Context forge;

    IPayloadContext(NetworkEvent.Context forge) {
        this.forge = forge;
    }

    /** The sender on the server, the local player on the client. */
    public Player player() {
        if (forge.getSender() != null) return forge.getSender();
        return Client.player();
    }

    public PacketFlow flow() {
        return forge.getDirection().getReceptionSide().isClient() ? PacketFlow.CLIENTBOUND : PacketFlow.SERVERBOUND;
    }

    public Connection connection() {
        return forge.getNetworkManager();
    }

    public CompletableFuture<Void> enqueueWork(Runnable work) {
        return forge.enqueueWork(work);
    }

    /** Sends {@code payload} back to where this one came from. */
    public void reply(CustomPacketPayload payload) {
        if (forge.getSender() != null) PacketDistributor.sendToPlayer(forge.getSender(), payload);
        else PacketDistributor.sendToServer(payload);
    }

    private static final class Client {
        static Player player() {
            return net.minecraft.client.Minecraft.getInstance().player;
        }
    }
}
