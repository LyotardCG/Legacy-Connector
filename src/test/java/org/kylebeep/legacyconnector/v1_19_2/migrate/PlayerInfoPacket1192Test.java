package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.BundlerInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundleDelimiterPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.GamePacketTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@link PlayerInfoPacket1192}: the player info packet mods build up to 1.19.2 is sent as the 1.21.1 packet its action and entries say. */
class PlayerInfoPacket1192Test {
    private static final GameProfile BOT = new GameProfile(new UUID(1, 2), "bot");

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static List<Packet<?>> sent(Packet<?> packet) {
        List<Packet<?>> out = new ArrayList<>();
        BundlerInfo.createForPacket(GamePacketTypes.CLIENTBOUND_BUNDLE, ClientboundBundlePacket::new, new ClientboundBundleDelimiterPacket())
                .unbundlePacket(packet, out::add);
        assertEquals(3, out.size());
        assertTrue(out.get(0) instanceof ClientboundBundleDelimiterPacket && out.get(2) instanceof ClientboundBundleDelimiterPacket);
        return List.of(out.get(1));
    }

    /** 1.16's way: an empty packet, then entries (an inner class of it) put into its list. */
    @Test
    void entriesPutIntoThePacketAreSent() {
        var packet = new PlayerInfoPacket1192(PlayerInfoPacket1192.Action.ADD_PLAYER, new ServerPlayer[0]);
        packet.getEntries().add(new PlayerUpdate1192(packet, BOT, 7, GameType.CREATIVE, Component.literal("Bot")));
        var update = (ClientboundPlayerInfoUpdatePacket) sent(packet).get(0);
        assertEquals(EnumSet.allOf(ClientboundPlayerInfoUpdatePacket.Action.class), update.actions());
        assertEquals(List.of(new ClientboundPlayerInfoUpdatePacket.Entry(BOT.getId(), BOT, true, 7, GameType.CREATIVE, Component.literal("Bot"), null)),
                update.entries());
    }

    @Test
    void eachActionChangesItsOwnValueAndRemovingIsTheOtherPacket() {
        for (var action : PlayerInfoPacket1192.Action.values()) {
            var packet = new PlayerInfoPacket1192(action, List.<ServerPlayer>of());
            packet.getEntries().add(new PlayerUpdate1192(BOT, 1, GameType.SURVIVAL, null));
            Packet<?> sent = sent(packet).get(0);
            if (action == PlayerInfoPacket1192.Action.REMOVE_PLAYER) {
                assertEquals(new ClientboundPlayerInfoRemovePacket(List.of(BOT.getId())), sent);
            } else if (action != PlayerInfoPacket1192.Action.ADD_PLAYER) {
                assertEquals(EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.valueOf(action.name())), ((ClientboundPlayerInfoUpdatePacket) sent).actions());
            }
        }
    }

    /** A bundle made of several packets, this one among them. */
    @Test
    void itGoesIntoAnotherBundle() {
        var packet = new PlayerInfoPacket1192(PlayerInfoPacket1192.Action.UPDATE_LATENCY, List.<ServerPlayer>of());
        BundlePacket<?> outer = new ClientboundBundlePacket(List.of(packet));
        assertTrue(outer.subPackets().iterator().next() instanceof ClientboundPlayerInfoUpdatePacket);
    }
}
