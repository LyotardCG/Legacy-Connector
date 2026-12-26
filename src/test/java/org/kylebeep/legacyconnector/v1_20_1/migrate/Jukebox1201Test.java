package org.kylebeep.legacyconnector.v1_20_1.migrate;

import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import io.netty.util.concurrent.ImmediateEventExecutor;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.login.ServerboundLoginAcknowledgedPacket;
import net.minecraft.network.protocol.status.ServerboundStatusRequestPacket;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The jukebox's old fields, and what {@code Connection.doSendPacket} was handed. */
class Jukebox1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void theListOfOneIsTheJukeboxsDisc() {
        var jukebox = new JukeboxBlockEntity(BlockPos.ZERO, Blocks.JUKEBOX.defaultBlockState());
        var items = Jukebox1201.items(jukebox);
        assertEquals(1, items.size());
        assertTrue(items.get(0).isEmpty());
        ItemStack disc = new ItemStack(Items.MUSIC_DISC_CAT);
        items.set(0, disc);
        assertSame(disc, jukebox.getTheItem());
        assertSame(disc, items.get(0));
        assertFalse(Jukebox1201.isPlaying(jukebox));
        assertThrows(IndexOutOfBoundsException.class, () -> items.get(1));
        items.clear();
        assertTrue(jukebox.getTheItem().isEmpty());
    }

    /** The handshake listener has no getConnection; null there ended the connection of a mod's hook on every received packet. */
    @Test
    void everyListenerTellsItsConnection() {
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var handshake = new net.minecraft.server.network.MemoryServerHandshakePacketListenerImpl(null, connection);
        assertSame(connection, org.kylebeep.legacyconnector.v1_19_2.migrate.ProbeGaps1192.connection(handshake));
        assertNull(org.kylebeep.legacyconnector.v1_19_2.migrate.ProbeGaps1192.connection(null));
    }

    @Test
    void aPacketsProtocolIsItsPackage() {
        assertEquals(ConnectionProtocol.PLAY, SentPackets1201.protocol(new ServerboundSwingPacket(InteractionHand.MAIN_HAND)));
        assertEquals(ConnectionProtocol.LOGIN, SentPackets1201.protocol(ServerboundLoginAcknowledgedPacket.INSTANCE));
        assertEquals(ConnectionProtocol.STATUS, SentPackets1201.protocol(ServerboundStatusRequestPacket.INSTANCE));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void nettysListenerTellsHowItWent() throws Exception {
        assertNull(SentPackets1201.futureListener(null));
        List<String> told = new ArrayList<>();
        GenericFutureListener listener = SentPackets1201.futureListener(new PacketSendListener() {
            @Override
            public void onSuccess() {
                told.add("sent");
            }

            @Override
            public net.minecraft.network.protocol.Packet<?> onFailure() {
                told.add("failed");
                return null;
            }
        });
        Future<Void> sent = ImmediateEventExecutor.INSTANCE.newSucceededFuture(null);
        listener.operationComplete(sent);
        listener.operationComplete(ImmediateEventExecutor.INSTANCE.newFailedFuture(new java.io.IOException("closed")));
        assertEquals(List.of("sent", "failed"), told);
    }
}
