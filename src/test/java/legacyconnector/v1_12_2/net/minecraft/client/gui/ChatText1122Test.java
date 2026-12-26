package legacyconnector.v1_12_2.net.minecraft.client.gui;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.Style;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;
import legacyconnector.v1_12_2.net.minecraft.util.text.event.ClickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.client.ChatPieces;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Texts1122;

/** 1.12.2's chat texts to and from the modern game's, and the piece of text under the mouse. */
class ChatText1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void offEndsAParentsOn() {
        ITextComponent text = new TextComponentString("a").setStyle(new Style().setBold(true).setItalic(true));
        text.appendSibling(new TextComponentString("b").setStyle(new Style().setBold(false)));
        var pieces = text.mcc$modern().toFlatList(net.minecraft.network.chat.Style.EMPTY);
        assertTrue(pieces.get(0).getStyle().isBold());
        assertFalse(pieces.get(1).getStyle().isBold());
        assertTrue(pieces.get(1).getStyle().isItalic(), "what it says nothing about is inherited");
    }

    @Test
    void aColourOfTheModernGameComesBackUntilAModSetsOne() {
        ITextComponent text = Texts1122.legacy(Component.literal("a").withColor(0x123456));
        assertNotNull(text.getStyle().getColor());
        assertEquals(0x123456, text.mcc$modern().getStyle().getColor().getValue());
        assertEquals(0x123456, text.createCopy().mcc$modern().getStyle().getColor().getValue());
        text.getStyle().setColor(TextFormatting.RED);
        assertEquals(ChatFormatting.RED.getColor(), text.mcc$modern().getStyle().getColor().getValue());
    }

    @Test
    void stylesDifferByWhatAClickDoes() {
        Style a = new Style().setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/a"));
        assertNotEquals(a, new Style());
        assertEquals(a, a.createShallowCopy());
        assertEquals(a.hashCode(), a.createDeepCopy().hashCode());
    }

    @Test
    void thePieceUnderTheMouseHasItsWords() {
        ITextComponent message = new TextComponentString("see ");
        message.appendSibling(new TextComponentString("here").setStyle(
                new Style().setColor(TextFormatting.BLUE).setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/help"))));
        var line = message.mcc$modern().getVisualOrderText();
        ITextComponent plain = GuiNewChat.mcc$piece(ChatPieces.at(line, 23, c -> 6 * c.getString().length()));
        assertEquals("see ", plain.getUnformattedComponentText(), "text without a style too");
        ITextComponent hit = GuiNewChat.mcc$piece(ChatPieces.at(line, 24, c -> 6 * c.getString().length()));
        assertEquals("\u00a79here", hit.getUnformattedComponentText());
        assertEquals("/help", hit.getStyle().getClickEvent().getValue());
        assertNull(GuiNewChat.mcc$piece(ChatPieces.at(line, 48, c -> 6 * c.getString().length())));
    }

    @Test
    void aTranslationKeepsWhatIsShownWithoutIt() {
        Component modern = Component.translatableWithFallback("mcc.no.such.key", "Welcome %s!", "Bob");
        ITextComponent text = Texts1122.legacy(modern);
        assertEquals("Welcome Bob!", text.getUnformattedText());
        assertEquals("Welcome Bob! (1)", text.createCopy().appendText(" (1)").mcc$modern().getString());
        assertEquals("<Bob> x", Texts1122.legacy(Component.translatableWithFallback("chat.type.text", "no", "Bob", "x")).getUnformattedText());
    }

    @Test
    void anyArgumentCanBeSent() {
        var text = new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation("k", null, TextFormatting.RED, 3);
        assertArrayEquals(new Object[] {"null", String.valueOf(TextFormatting.RED), 3}, ((net.minecraft.network.chat.contents.TranslatableContents) text.mcc$modern().getContents()).getArgs());
    }

    @Test
    void anItemThatIsNoneSaysSo() {
        var event = new legacyconnector.v1_12_2.net.minecraft.util.text.event.HoverEvent(legacyconnector.v1_12_2.net.minecraft.util.text.event.HoverEvent.Action.SHOW_ITEM, new TextComponentString("{}"));
        assertEquals("Invalid Item!", event.mcc$modern().getValue(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT).getString());
    }
}
