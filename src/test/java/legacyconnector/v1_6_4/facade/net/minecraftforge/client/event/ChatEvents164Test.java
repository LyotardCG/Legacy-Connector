package legacyconnector.v1_6_4.facade.net.minecraftforge.client.event;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

/** Forge's chat events as mods for 1.4.7 to 1.6.4 read and write them. */
class ChatEvents164Test {
    private static legacyconnector.v1_7_10.net.minecraftforge.client.event.ClientChatReceivedEvent received() {
        return new legacyconnector.v1_7_10.net.minecraftforge.client.event.ClientChatReceivedEvent(
                IChatComponent.mcc$fromModern(Component.literal("hi").withStyle(ChatFormatting.RED)));
    }

    @Test
    void in164AMessageIsJson() {
        var event = received();
        ChatMessageComponent read = ChatMessageComponent.createFromJson(ClientChatReceivedEvent.get(event, true));
        assertEquals("\u00a7chi", read.toStringWithFormatting(true));
        ClientChatReceivedEvent.set(event, ChatMessageComponent.createFromText("ho").setColor(EnumChatFormatting.BLUE).toJson(), true);
        assertEquals(Component.literal("ho").withStyle(ChatFormatting.BLUE), event.message.mcc$toModern());
    }

    @Test
    void before164ItIsTheLineAndOnlyNullChangesIt() {
        var event = received();
        assertEquals("\u00a7chi", ClientChatReceivedEvent.get(event, false));
        ClientChatReceivedEvent.set(event, "other", false);
        assertEquals("\u00a7chi", ClientChatReceivedEvent.get(event, false));
        ClientChatReceivedEvent.set(event, null, false);
        assertNull(event.message);
    }

    @Test
    void theServersLineIsTheWholeOne() {
        var event = new legacyconnector.v1_7_10.net.minecraftforge.event.ServerChatEvent(null, "hi", new ChatComponentTranslation("chat.type.text", "Steve", "hi"));
        assertEquals("<> hi", legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$line(event));
        legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$set$line(event, "[A] Steve: hi");
        assertEquals("[A] Steve: hi", event.component.mcc$toModern().getString());
        legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$set$component(event, ChatMessageComponent.createFromText("whole"));
        assertEquals("whole", event.component.mcc$toModern().getString());
        assertEquals("whole", legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$component(event).toString());
    }

    private static legacyconnector.v1_7_10.net.minecraftforge.event.ServerChatEvent said() {
        return new legacyconnector.v1_7_10.net.minecraftforge.event.ServerChatEvent(null, "hi", new ChatComponentTranslation("chat.type.text", "Steve", "hi"));
    }

    @Test
    void theServersLineChangedInPlaceCounts() {
        var event = said();
        var line = legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$component(event);
        assertSame(line, legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$component(event));
        var untouched = event.component;
        assertFalse(event.isCanceled());
        assertSame(untouched, event.component, "only read");
        line.setColor(EnumChatFormatting.RED);
        assertFalse(event.isCanceled()); // what the bus asks before the next handler
        assertEquals(ChatFormatting.RED.getColor(), event.component.mcc$toModern().toFlatList(net.minecraft.network.chat.Style.EMPTY).get(0).getStyle().getColor().getValue());
        assertSame(line, legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$component(event));
        line.addText(" [VIP]");
        event.isCanceled();
        assertEquals("<Steve> hi [VIP]", event.component.getUnformattedText());
        var other = ChatMessageComponent.createFromText("a");
        legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$set$component(event, other);
        other.addText("b");
        event.isCanceled();
        assertEquals("ab", event.component.getUnformattedText(), "the one a mod put there too");
        legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$set$component(event, null);
        assertNull(event.component);
        assertNull(legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$component(event));
    }

    @Test
    void the15LineFollowsTheOtherVersionsMods() {
        var event = said();
        event.component = new ChatComponentTranslation("%s", "[Admin] Steve: hi");
        assertEquals("[Admin] Steve: hi", legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$line(event));
        legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$set$line(event, "mine");
        assertEquals("mine", legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$line(event));
        event.component = null;
        assertNull(legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$line(event));
    }

    @Test
    void offStaysOff() {
        var message = ChatMessageComponent.createFromText("a").setBold(true).appendComponent(ChatMessageComponent.createFromText("b").setBold(false));
        for (var read : new ChatMessageComponent[] {ChatMessageComponent.createFromJson(message.toJson()), ChatMessageComponent.mcc$of(message.mcc$toLegacy())}) {
            assertEquals("ab", read.toString());
            var pieces = read.mcc$toLegacy().mcc$toModern().toFlatList(net.minecraft.network.chat.Style.EMPTY);
            assertTrue(pieces.get(0).getStyle().isBold());
            assertFalse(pieces.get(pieces.size() - 1).getStyle().isBold());
        }
    }

    @Test
    void addingToWordsLeavesThemTheirColour() {
        var message = ChatMessageComponent.createFromText("A").setColor(EnumChatFormatting.RED).addText("B").setColor(EnumChatFormatting.BLUE);
        assertNull(message.getText());
        var pieces = message.mcc$toLegacy().mcc$toModern().toFlatList(net.minecraft.network.chat.Style.EMPTY);
        assertEquals(ChatFormatting.RED.getColor(), pieces.get(0).getStyle().getColor().getValue());
        assertEquals(ChatFormatting.BLUE.getColor(), pieces.get(1).getStyle().getColor().getValue());
        assertThrows(IllegalArgumentException.class, () -> message.setColor(EnumChatFormatting.BOLD));
    }

    @Test
    void theJsonIs164s() {
        assertEquals("{\"translate\":\"chat.type.text\",\"using\":[\"Steve\",\"hi\"]}",
                ChatMessageComponent.createFromTranslationWithSubstitutions("chat.type.text", "Steve", "hi").toJson());
        assertEquals("<Steve> hi", ChatMessageComponent.createFromJson("{\"translate\":\"chat.type.text\",\"using\":[\"Steve\",\"hi\"]}").toString());
        assertEquals("<Steve> hi", ChatMessageComponent.createFromJson("{\"translate\":\"chat.type.text\",\"with\":[\"Steve\",\"hi\"]}").toString());
        var parts = ChatMessageComponent.createFromJson("{\"text\":[\"a\",{\"text\":\"b\",\"color\":\"red\"}]}");
        assertEquals("a\u00a7cb", parts.toStringWithFormatting(true));
        assertEquals("{\"text\":[\"a\",{\"color\":\"red\",\"text\":\"b\"}]}", parts.toJson());
        assertEquals("ab", ChatMessageComponent.createFromJson("{\"text\":\"a\",\"extra\":[{\"text\":\"b\"}]}").toString());
    }
}
