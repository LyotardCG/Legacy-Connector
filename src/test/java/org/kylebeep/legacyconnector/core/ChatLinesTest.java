package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.ServerChatEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** What mods of old versions make of a player's whole line of chat. */
class ChatLinesTest {
    private static Component line(Component name, Object words) {
        return Component.translatable("chat.type.text", name, words);
    }

    private static final Component NAME = Component.literal("Steve");
    private ServerChatEvent event;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void aPlayerSaysHi() throws ReflectiveOperationException {
        var player = Allocated.of(net.minecraft.server.level.ServerPlayer.class);
        Allocated.set(player, net.minecraft.world.entity.player.Player.class, "gameProfile", new com.mojang.authlib.GameProfile(new java.util.UUID(0, 1), "Steve"));
        event = new ServerChatEvent(player, "hi", Component.literal("hi"));
    }

    @Test
    void anUnchangedLineLeavesTheMessageAlone() {
        ChatLines.answer(event, line(NAME, "hi"), line(NAME, "hi"));
        assertEquals(Component.literal("hi"), event.getMessage());
        assertNull(ChatLines.line(event));
        assertFalse(event.isCanceled());
    }

    @Test
    void newWordsAreTheMessageWithoutASecondName() {
        ChatLines.answer(event, line(NAME, "hi"), line(NAME, Component.literal("ho").withStyle(ChatFormatting.RED)));
        assertEquals(Component.literal("ho").withStyle(ChatFormatting.RED), event.getMessage());
        assertNull(ChatLines.line(event));
        ChatLines.answer(event, line(NAME, "ho"), line(NAME, "hey"));
        assertEquals(Component.literal("hey"), event.getMessage());
    }

    @Test
    void anotherLineIsKeptWhole() {
        Component left = line(Component.literal("[Admin] Steve"), "hi");
        ChatLines.answer(event, line(NAME, "hi"), left);
        assertEquals(left, ChatLines.line(event));
        assertEquals(Component.literal("hi"), event.getMessage());
        Component again = Component.literal("something else");
        ChatLines.answer(event, left, again);
        assertEquals(again, ChatLines.line(event), "the next version's mods go on from it");
        assertNull(ChatLines.words(line(NAME, "hi"), line(NAME, "hi").copy().append("!")));
        assertNull(ChatLines.words(line(NAME, "hi"), line(NAME, "hi").copy().withStyle(ChatFormatting.RED)));
    }

    @Test
    void noLineDropsTheMessage() {
        ChatLines.answer(event, line(NAME, "hi"), null);
        assertTrue(event.isCanceled());
    }

    /** Sent as chat with a type of its own: old clients' mods tell a player's words from the system's. */
    @Test
    void aRewrittenLineArrivesAsChat() {
        Component line = Component.literal("[Admin] Steve: hi").withStyle(ChatFormatting.RED);
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),
                net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY));
        var type = new net.minecraft.network.chat.ChatType.Bound(ChatLines.bound(NAME).chatType(), NAME, java.util.Optional.empty());
        net.minecraft.network.chat.ChatType.DIRECT_STREAM_CODEC.encode(buffer, type.chatType().value());
        var read = new net.minecraft.network.chat.ChatType.Bound(net.minecraft.core.Holder.direct(net.minecraft.network.chat.ChatType.DIRECT_STREAM_CODEC.decode(buffer)), NAME, java.util.Optional.empty());
        assertTrue(ChatLines.isLine(read), "also after the network");
        Component shown = read.decorate(line);
        assertEquals(line.getString(), shown.getString());
        assertEquals(line, ChatLines.received(read, shown));
        assertFalse(ChatLines.isLine(null));
        assertSame(line, ChatLines.received(null, line));
    }
}
