package legacyconnector.v1_7_10.net.minecraft.client.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent;
import legacyconnector.v1_7_10.net.minecraft.event.ClickEvent;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentText;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation;
import legacyconnector.v1_7_10.net.minecraft.util.ChatStyle;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;

/** 1.7.10's chat texts: styles that inherit, the text with its codes, there and back from the modern game's, and what the chat window keeps of them. */
class ChatText1710Test {
    private static IChatComponent red(String text) {
        return new ChatComponentText(text).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED));
    }

    private static final ClickEvent CLICK = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/help");

    @Test
    void theCodesStandAroundEachPiece() {
        assertEquals("\u00a7ca\u00a7r\u00a7cb\u00a7r", red("a").appendText("b").getFormattedText(), "the second inherits the colour");
        assertEquals("ab", red("a").appendText("b").getUnformattedText());
        assertEquals("plain\u00a7r", new ChatComponentText("plain").getFormattedText());
        IChatComponent late = new ChatComponentText("a").appendText("b");
        late.setChatStyle(new ChatStyle().setBold(true));
        assertEquals("\u00a7la\u00a7r\u00a7lb\u00a7r", late.getFormattedText(), "a style given afterwards reaches the siblings");
    }

    @Test
    void walkingOverATextGivesCopiesOfItsSiblings() {
        IChatComponent text = red("a").appendText("b");
        List<IChatComponent> pieces = new ArrayList<>();
        text.forEach(pieces::add);
        assertSame(text, pieces.get(0));
        assertNotSame(text.getSiblings().get(0), pieces.get(1));
        assertEquals(text.getSiblings().get(0), pieces.get(1));
        pieces.get(1).getChatStyle().setColor(EnumChatFormatting.BLUE);
        assertEquals(EnumChatFormatting.RED, text.getSiblings().get(0).getChatStyle().getColor());
    }

    @Test
    void aTranslationsArgumentKeepsItsStyleInTheLine() {
        IChatComponent line = new ChatComponentTranslation("mcc.no.such.key", red("x"));
        line.getChatStyle().setBold(true);
        assertEquals("\u00a7lmcc.no.such.key\u00a7r", line.getFormattedText());
        assertTrue(((IChatComponent) ((ChatComponentTranslation) line).getFormatArgs()[0]).getChatStyle().getBold());
        List<IChatComponent> pieces = new ArrayList<>();
        line.forEach(pieces::add);
        assertFalse(pieces.contains(line), "a translation walks over its words, not itself");
    }

    @Test
    void aModernTextArrivesWithItsStyleAndGoesBackUnchanged() {
        Style style = Style.EMPTY.withColor(ChatFormatting.GREEN).withBold(false)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.OPEN_URL, "https://example.org"));
        IChatComponent text = IChatComponent.mcc$fromModern(Component.literal("a").withStyle(style));
        assertEquals("a", assertInstanceOf(ChatComponentText.class, text).getChatComponentText_TextValue());
        assertEquals(EnumChatFormatting.GREEN, text.getChatStyle().getColor());
        assertEquals("https://example.org", text.getChatStyle().getChatClickEvent().getValue());
        for (Component modern : new Component[] {
                Component.literal("a").withStyle(style),
                Component.literal("a").withColor(0x123456).append(Component.translatable("k", Component.literal("arg").withStyle(style), 3)),
                Component.translatableWithFallback("k", "else").withStyle(s -> s.withInsertion("i")), Component.keybind("key.jump"), Component.empty()}) {
            assertEquals(modern, IChatComponent.mcc$fromModern(modern).mcc$toModern());
        }
        IChatComponent line = IChatComponent.mcc$fromModern(Component.translatable("k", "one"));
        assertEquals("k", assertInstanceOf(ChatComponentTranslation.class, line).getKey());
    }

    /** ChatType makes the arguments of a player's line a Component[], which an old text cannot be put into. */
    @Test
    void aModPutsItsTextAmongTheArgumentsOfAPlayersLine() {
        var said = Component.translatable("chat.type.text", (Object[]) new Component[] {Component.literal("Dev"), Component.literal("home")});
        var old = assertInstanceOf(ChatComponentTranslation.class, IChatComponent.mcc$fromModern(said));
        old.getFormatArgs()[1] = red("there").setChatStyle(new ChatStyle().setChatClickEvent(CLICK));
        assertEquals("<Dev> there", old.getUnformattedText());
        var copy = new ChatComponentTranslation("%s", (Object[]) new String[] {"a"}).createCopy();
        ((ChatComponentTranslation) copy).getFormatArgs()[0] = red("b");
        assertEquals("b", copy.getUnformattedText());
    }

    @Test
    void whatAModSetsWinsOverTheModernStyle() {
        IChatComponent text = IChatComponent.mcc$fromModern(Component.literal("a").withColor(0x123456));
        assertNull(text.getChatStyle().getColor());
        text.getChatStyle().setColor(EnumChatFormatting.RED);
        assertEquals(Component.literal("a").withStyle(ChatFormatting.RED), text.mcc$toModern());
        text.getChatStyle().setColor(null);
        assertNull(text.mcc$toModern().getStyle().getColor());
    }

    @Test
    void thePrintedLineKeepsItsClicks() {
        IChatComponent message = red("see ");
        IChatComponent link = new ChatComponentText("here");
        link.getChatStyle().setChatClickEvent(CLICK);
        Component line = GuiNewChat.mcc$line(message.appendSibling(link));
        assertEquals("see here", line.getString());
        List<Component> pieces = line.toFlatList(Style.EMPTY);
        assertNull(pieces.get(0).getStyle().getClickEvent());
        assertEquals("/help", pieces.get(1).getStyle().getClickEvent().getValue());
        assertEquals(ChatFormatting.RED.getColor(), pieces.get(1).getStyle().getColor().getValue());
    }

    @Test
    void thePieceUnderTheMouseHasItsWords() {
        IChatComponent message = red("see ");
        IChatComponent link = new ChatComponentText("here");
        link.getChatStyle().setChatClickEvent(CLICK).setColor(EnumChatFormatting.BLUE);
        var line = GuiNewChat.mcc$line(message.appendSibling(link)).getVisualOrderText();
        assertEquals("\u00a7csee ", piece(line, 0).getUnformattedTextForChat());
        IChatComponent hit = piece(line, 24);
        assertEquals("\u00a79here", hit.getUnformattedTextForChat());
        assertEquals(CLICK, hit.getChatStyle().getChatClickEvent());
        assertNull(piece(line, 48));
    }

    private static IChatComponent piece(net.minecraft.util.FormattedCharSequence line, int x) {
        return GuiNewChat.mcc$piece(org.kylebeep.legacyconnector.core.client.ChatPieces.at(line, x, c -> 6 * c.getString().length()));
    }

    @Test
    void in164NothingClosesAPiece() {
        var c = ChatMessageComponent.createFromText("a").setColor(EnumChatFormatting.RED);
        assertEquals("\u00a7ca", c.toStringWithFormatting(true));
        assertEquals("a", c.toStringWithFormatting(false));
        assertEquals("\u00a7r\u00a7la", ChatMessageComponent.createFromText("a").setBold(true).toStringWithFormatting(true));
        assertEquals("\u00a7ca\u00a7rb", ChatMessageComponent.mcc$codes(IChatComponent.mcc$fromModern(
                Component.empty().append(Component.literal("a").withStyle(ChatFormatting.RED)).append("b")), true));
        assertEquals("<x> hi", ChatMessageComponent.mcc$codes(new ChatComponentText("<x> hi"), true));
    }

    @org.junit.jupiter.api.BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void aStyleThatServedInAnotherMessageBringsNothingAlong() {
        ChatStyle a = new ChatStyle().setBold(true), b = new ChatStyle().setColor(EnumChatFormatting.GREEN);
        new ChatComponentText("1").setChatStyle(a).appendSibling(new ChatComponentText("x").setChatStyle(b));
        IChatComponent second = new ChatComponentText("2").setChatStyle(b);
        assertEquals(Component.literal("2").withStyle(ChatFormatting.GREEN), second.mcc$toModern(), "sent: only what the style says itself");
        assertTrue(GuiNewChat.mcc$line(second).toFlatList(Style.EMPTY).get(0).getStyle().isBold(), "printed by the client: what it inherits too");
        second.appendSibling(new ChatComponentText("y\u00a7rz").setChatStyle(a)); // each is the other's parent now
        assertEquals("2yz", second.mcc$toModern().getString());
    }

    @Test
    void noTextIsTheWordNull() {
        IChatComponent none = new ChatComponentText(null);
        assertEquals("null", GuiNewChat.mcc$line(none).getString());
        assertEquals("null", none.mcc$toModern().getString());
    }

    @Test
    void aResetCodeEndsTheStyleToo() {
        IChatComponent text = new ChatComponentText("A \u00a7bB\u00a7r C");
        text.getChatStyle().setColor(EnumChatFormatting.GOLD).setBold(true).setChatClickEvent(CLICK);
        for (Component line : new Component[] {text.mcc$toModern(), GuiNewChat.mcc$line(text)}) {
            var pieces = line.toFlatList(Style.EMPTY);
            assertEquals(List.of("A \u00a7bB", " C"), pieces.stream().map(Component::getString).toList());
            Style behind = pieces.get(1).getStyle();
            assertEquals(ChatFormatting.WHITE.getColor(), behind.getColor().getValue());
            assertFalse(behind.isBold());
            assertEquals("/help", behind.getClickEvent().getValue());
        }
        assertEquals(Component.literal("a\u00a7rb"), new ChatComponentText("a\u00a7rb").mcc$toModern(), "a plain text stays one piece");
    }

    @Test
    void aTranslationIsWalkedPieceByPiece() {
        IChatComponent words = new ChatComponentText("").appendText("hi");
        IChatComponent line = new ChatComponentTranslation("chat.type.text", new ChatComponentText("Bob"), words);
        assertEquals("<\u00a7rBob\u00a7r> \u00a7r\u00a7rhi\u00a7r", line.getFormattedText(), "the empty piece too");
        assertEquals("<Bob> ", line.getUnformattedTextForChat(), "of an argument its own words");
        assertEquals("<Bob> hi", line.getUnformattedText());
        assertEquals("<a> null", new ChatComponentTranslation("chat.type.text", 'a', null).getUnformattedText());
        assertEquals("%s %s", new ChatComponentTranslation("%s %s", "one").getUnformattedText(), "too few arguments");
    }

    @Test
    void anyArgumentCanBeSent() {
        var id = new java.util.UUID(1, 2);
        var sent = (net.minecraft.network.chat.contents.TranslatableContents) new ChatComponentTranslation("k", null, EnumChatFormatting.RED, id, 'c', 3, true, "s").mcc$toModern().getContents();
        assertArrayEquals(new Object[] {"null", String.valueOf(EnumChatFormatting.RED), id.toString(), "c", 3, true, "s"}, sent.getArgs());
    }

    @Test
    void contentsOfTheModernGameAreComparedToo() {
        IChatComponent jump = IChatComponent.mcc$fromModern(Component.keybind("key.jump"));
        assertNotEquals(jump, IChatComponent.mcc$fromModern(Component.keybind("key.attack")));
        assertEquals(jump, IChatComponent.mcc$fromModern(Component.keybind("key.jump")));
        assertEquals(jump.hashCode(), jump.createCopy().hashCode());
    }

    @Test
    void aFormatGivenAsTheColour() {
        IChatComponent red = red("a");
        red.appendSibling(new ChatComponentText("b").setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RESET)));
        red.appendSibling(new ChatComponentText("c").setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BOLD)));
        red.getChatStyle().setItalic(true);
        var pieces = red.mcc$toModern().toFlatList(Style.EMPTY);
        assertEquals(ChatFormatting.WHITE.getColor(), pieces.get(1).getStyle().getColor().getValue());
        assertTrue(pieces.get(1).getStyle().isItalic(), "its code stood before the formats'");
        assertTrue(pieces.get(2).getStyle().isBold());
        assertEquals(ChatFormatting.WHITE.getColor(), pieces.get(2).getStyle().getColor().getValue());
    }

    @Test
    void aFileOpensOnlyFromTheClientsOwnLines() {
        IChatComponent text = new ChatComponentText("shot.png");
        text.getChatStyle().setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, "shot.png"));
        assertNull(text.mcc$toModern().getStyle().getClickEvent());
        assertEquals("shot.png", GuiNewChat.mcc$line(text).toFlatList(Style.EMPTY).get(0).getStyle().getClickEvent().getValue());
    }

    @Test
    void anItemsLinkHasItsTooltip() {
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        var stack = new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_apple, 3, 0);
        IChatComponent link = stack.func_151000_E();
        assertEquals("[" + stack.getDisplayName() + "]", link.getUnformattedText());
        assertEquals(stack.getRarity().rarityColor, link.getChatStyle().getColor());
        var sent = link.mcc$toModern().getStyle().getHoverEvent();
        var shown = sent.getValue(net.minecraft.network.chat.HoverEvent.Action.SHOW_ITEM).getItemStack();
        assertTrue(shown.is(net.minecraft.world.item.Items.GOLDEN_APPLE));
        assertEquals(3, shown.getCount());
        var back = ChatStyle.mcc$of(Style.EMPTY.withHoverEvent(sent)).getChatHoverEvent();
        assertEquals(link.getChatStyle().getChatHoverEvent(), back, "read again it is the same text");
        assertEquals(sent, back.mcc$modern());
        var pieces = new ArrayList<IChatComponent>();
        new ChatComponentTranslation("chat.type.text", "Bob", link).forEach(pieces::add);
        assertEquals(link.getChatStyle().getChatHoverEvent(), pieces.get(pieces.size() - 1).getChatStyle().getChatHoverEvent());
        var bad = new legacyconnector.v1_7_10.net.minecraft.event.HoverEvent(legacyconnector.v1_7_10.net.minecraft.event.HoverEvent.Action.SHOW_ITEM, new ChatComponentText("{nothing"));
        assertEquals("Invalid Item!", bad.mcc$modern().getValue(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT).getString());
    }

    @Test
    void anAchievementsNameHasItsTooltip() {
        var name = legacyconnector.v1_7_10.net.minecraft.stats.AchievementList.diamonds.getStatName();
        assertEquals(EnumChatFormatting.GREEN, name.getChatStyle().getColor());
        assertEquals("achievement.diamonds", name.getChatStyle().getChatHoverEvent().getValue().getUnformattedText());
        String tip = name.mcc$toModern().getStyle().getHoverEvent().getValue(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT).getString();
        assertEquals(// sent as keys: the client reads them in its own language, old keys too
                List.of("achievement.diamonds", "Achievement", "achievement.diamonds.desc"), List.of(tip.split("\n")));
        assertEquals("[" + name.getUnformattedText() + "]", legacyconnector.v1_7_10.net.minecraft.stats.AchievementList.diamonds.func_150955_j().getUnformattedText());
    }

    @Test
    void aLinksPartsAreCountedWithTheEmptyOnes() {
        var chat = legacyconnector.v1_7_10.net.minecraftforge.common.ForgeHooks.newChatWithLinks("http://a.bc");
        assertEquals(List.of("", "http://a.bc", ""), chat.getSiblings().stream().map(IChatComponent::getUnformattedText).toList());
    }
}
