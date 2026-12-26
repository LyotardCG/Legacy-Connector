package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiIngame;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiNewChat;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.OwnChat1122;

/** A mod's {@code GuiNewChat} in the HUD's private chat field is the chat the game uses. */
class OwnChat1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void theChatPutIntoTheHudIsItsChat() {
        GuiIngame hud = new GuiIngame(null);
        assertSame(GuiNewChat.mcc$INSTANCE, hud.getChatGUI());
        OwnChat1122 own = new OwnChat1122();
        ObfuscationReflectionHelper.setPrivateValue(GuiIngame.class, hud, own, "persistantChatGUI");
        assertSame(own, hud.getChatGUI());
        assertTrue(Chat1122.isOwn(own));
        assertFalse(Chat1122.isOwn(GuiNewChat.mcc$INSTANCE));
    }

    @Test
    void theGameLearnsWhetherItsOwnPartWasDone() {
        OwnChat1122 own = new OwnChat1122();
        var sent = Chat1122.ask(own, "testing", c -> {
            c.addToSentMessages("hello");
            return null;
        });
        assertFalse(sent.gameReached(), "the mod kept it to itself: the game's chat keeps a copy");
        assertEquals(List.of("hello"), own.sent);
        var scrolled = Chat1122.ask(own, "testing", c -> {
            c.scroll(3);
            return null;
        });
        assertTrue(scrolled.gameReached(), "super was called: not a second time");
        assertEquals(3, own.scrolled);
    }

    @Test
    void aFailingChatGivesNoAnswer() {
        assertTrue(Chat1122.ask(new OwnChat1122(), "testing", GuiNewChat::getLineCount).failed());
    }

    /** What happened to the game's list, in order. */
    private final List<String> game = new java.util.ArrayList<>();

    /** Gives a chat of a mod, which does {@code own} with it, a message; true when the game has nothing left to do. */
    private boolean give(java.util.function.BiConsumer<GuiNewChat, ITextComponent> own) {
        return Chat1122.add(new OwnChat1122() {
            @Override
            public void printChatMessage(ITextComponent message) {
                own.accept(this, message);
            }
        }, new TextComponentString("hello"), () -> game.add("original"));
    }

    private void line(ITextComponent message) {
        if (!Chat1122.passOn(message)) Chat1122.gamePart(() -> game.add(message.getUnformattedText()));
    }

    @Test
    void aMessagePassedOnUnchangedIsTheGamesOwn() {
        assertFalse(give((chat, message) -> chat.printChatMessageWithOptionalDeletion(message, 0)), "the game goes on with the message it has");
        assertEquals(List.of(), game);
    }

    @Test
    void whatTheChatDoesAfterwardsComesAfterwards() {
        assertTrue(give((chat, message) -> {
            line(message);
            line(new TextComponentString("more"));
        }));
        assertEquals(List.of("original", "more"), game);
    }

    @Test
    void aChangedMessageTakesThePlaceOfTheOriginal() {
        assertTrue(give((chat, message) -> line(new TextComponentString("[12:00] hello"))));
        assertEquals(List.of("[12:00] hello"), game);
    }

    @Test
    void aChatThatFailsDoublesNothing() {
        assertTrue(give((chat, message) -> {
            line(new TextComponentString("changed"));
            throw new IllegalStateException("the mod's own fault");
        }));
        assertEquals(List.of("changed"), game);
        game.clear();
        assertFalse(give((chat, message) -> {
            line(message);
            throw new IllegalStateException("the mod's own fault");
        }), "passed on, but not in the list yet");
        assertFalse(give((chat, message) -> {
            throw new IllegalStateException("the mod's own fault");
        }));
        assertEquals(List.of(), game);
    }

    @Test
    void anotherThreadsChatIsItsOwnMatter() throws InterruptedException {
        give((chat, message) -> {
            Thread other = new Thread(() -> game.add("passed on " + Chat1122.passOn(message)));
            other.start();
            try {
                other.join();
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        });
        assertEquals(List.of("passed on false"), game);
    }

    @Test
    void modernStylesReachTheModsChat() {
        ITextComponent read = ITextComponent.Serializer.jsonToComponent(
                "{\"text\":\"a\",\"color\":\"#FF5454\",\"hoverEvent\":{\"action\":\"show_text\",\"contents\":{\"text\":\"tip\"}}}");
        assertEquals(TextFormatting.RED, read.getStyle().getColor());
        assertEquals("tip", read.getStyle().getHoverEvent().getValue().getUnformattedText());
        ITextComponent item = ITextComponent.Serializer.jsonToComponent(
                "{\"text\":\"a\",\"hoverEvent\":{\"action\":\"show_item\",\"contents\":{\"id\":\"minecraft:apple\",\"count\":2}}}");
        assertTrue(item.getStyle().getHoverEvent().getValue().getUnformattedText().contains("minecraft:apple"));
    }
}
