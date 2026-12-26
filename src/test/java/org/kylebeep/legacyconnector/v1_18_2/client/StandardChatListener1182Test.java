package org.kylebeep.legacyconnector.v1_18_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_18_2.migrate.LegacyChatType1182;

/** A message the game adds goes through the hosted handle: what a hook makes of the message is what 1.21.1's own adding gets. */
@org.junit.jupiter.api.Timeout(value = 20, threadMode = org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD)
class StandardChatListener1182Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @AfterEach
    void forget() throws Exception {
        listener(null);
    }

    private static void listener(StandardChatListener1182 listener) throws Exception {
        var f = StandardChatListener1182.class.getDeclaredField("instance");
        f.setAccessible(true);
        f.set(null, listener);
    }

    /** A game with a chat, and a listener whose handle a mod changed: it answers another text. */
    private static StandardChatListener1182 changing() throws Exception {
        return changing(() -> {});
    }

    private static StandardChatListener1182 changing(Runnable head) throws Exception {
        Minecraft game = Allocated.of(Minecraft.class);
        Gui gui = Allocated.of(Gui.class);
        Allocated.set(gui, Gui.class, "chat", Allocated.of(ChatComponent.class));
        Allocated.set(game, Minecraft.class, "gui", gui);
        return new StandardChatListener1182(game) {
            @Override
            public void handle(LegacyChatType1182 type, Component message, UUID sender) {
                if (!message.getString().equals("line")) head.run();
                super.handle(type, Component.literal("changed"), sender);
            }
        };
    }

    @Test
    void aChangedMessageIsTheOneAdded() throws Exception {
        listener(changing());
        List<String> added = new ArrayList<>();
        StandardChatListener1182.around(LegacyChatType1182.CHAT, Component.literal("said"), new UUID(1, 2), text -> {
            assertThrows(NullPointerException.class, () -> StandardChatListener1182.enqueueMessage(Component.literal("extra")), "another line meanwhile goes to the chat itself (none here)");
            added.add(text.getString());
        });
        assertEquals(List.of("changed"), added);
        assertThrows(NullPointerException.class, () -> StandardChatListener1182.enqueueMessage(Component.literal("later")), "nothing is left for the next message");
        assertEquals(List.of("changed"), added);
    }

    /** A hook at the head of the step that shows a line of its own: the message after it is still added by the game, with its signature and tag. */
    @Test
    void aLineShownFirstTakesNothingFromTheMessage() throws Exception {
        List<String> added = new ArrayList<>();
        listener(changing(() -> StandardChatListener1182.around(LegacyChatType1182.CHAT, Component.literal("line"), new UUID(3, 4), text -> added.add("line"))));
        StandardChatListener1182.around(LegacyChatType1182.CHAT, Component.literal("said"), new UUID(1, 2), text -> added.add(text.getString()));
        assertEquals(List.of("line", "changed"), added);
    }
}
