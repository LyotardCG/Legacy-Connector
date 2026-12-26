package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

class ChatListeners164Test {
    @BeforeAll static void boot() {
        GameForTests.boot();
    }

    /** A chat plugin or a mute sees the line a listener made of a command, and may rewrite or drop it. */
    @Test void theChatEventIsAskedForALineMadeOfACommand() throws Exception {
        var player = Allocated.of(ServerPlayer.class);
        Allocated.set(player, net.minecraft.world.entity.player.Player.class, "gameProfile", new com.mojang.authlib.GameProfile(new java.util.UUID(1, 2), "someone"));
        List<String> seen = new ArrayList<>();
        Consumer<ServerChatEvent> mute = e -> {
            if (e.getPlayer() != player) return;
            seen.add(e.getRawText());
            if (e.getRawText().contains("secret")) e.setCanceled(true);
            else e.setMessage(Component.literal("<" + e.getRawText() + ">"));
        };
        var shutdown = NeoForge.EVENT_BUS.getClass().getDeclaredField("shutdown");
        shutdown.setAccessible(true);
        boolean before = shutdown.getBoolean(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.start();
        NeoForge.EVENT_BUS.addListener(ServerChatEvent.class, mute);
        try {
            assertEquals("<hello>", ChatListeners164.shown(player, "hello").getString());
            assertNull(ChatListeners164.shown(player, "a secret"));
            assertEquals(List.of("hello", "a secret"), seen);
        } finally {
            NeoForge.EVENT_BUS.unregister(mute);
            if (before) shutdown.setBoolean(NeoForge.EVENT_BUS, true);
        }
    }
}
