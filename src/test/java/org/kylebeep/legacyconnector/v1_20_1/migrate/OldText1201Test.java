package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Text components as 1.20.1's {@code Component.Serializer} and {@code Style.Serializer} read them (read in their bytecode, 1.16.5 to 1.20.1). */
class OldText1201Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Style style(String members) {
        MutableComponent text = MiscCompat.fromJson("{\"text\":\"a\"," + members + "}");
        assertEquals("a", text.getString());
        return text.getStyle();
    }

    @Test
    void anUnknownColourIsNoColour() {
        assertNull(style("\"color\":\"none\"").getColor());
        assertNull(style("\"color\":\"#red\"").getColor());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.RED), style("\"color\":\"red\"").getColor());
        assertEquals(0x12ABEF, style("\"color\":\"#12ABEF\"").getColor().getValue());
        assertEquals(0x12ABEF, style("\"color\":\"#7F12ABEF\"").getColor().getValue());
        // in every part of the text, and the rest of it stays
        MutableComponent parts = MiscCompat.fromJson("[\"\",{\"text\":\"new version\",\"color\":\"none\",\"bold\":\"true\"},{\"translate\":\"x %s\",\"with\":[{\"text\":\"1\",\"color\":\"?\"}]}]");
        assertEquals("new versionx 1", parts.getString().replace("x %s", "x 1"));
        assertTrue(parts.getSiblings().get(0).getStyle().isBold());
    }

    @Test
    void flagsAreReadAsGsonReadsABoolean() {
        assertTrue(style("\"italic\":\"true\"").isItalic());
        assertFalse(style("\"italic\":1").isItalic());
    }

    @Test
    void aClickWithoutAKnownActionIsPassedOver() {
        assertNull(style("\"clickEvent\":{\"action\":\"no_such_action\",\"value\":\"x\"}").getClickEvent());
        assertNull(style("\"clickEvent\":{\"action\":\"open_file\",\"value\":\"x\"}").getClickEvent());
        assertNull(style("\"clickEvent\":{\"action\":\"open_url\"}").getClickEvent());
        assertEquals(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, "2"), style("\"clickEvent\":{\"action\":\"change_page\",\"value\":2}").getClickEvent());
    }

    @Test
    void hoverText() {
        assertNull(style("\"hoverEvent\":{\"action\":\"no_such_action\",\"value\":\"x\"}").getHoverEvent());
        assertNull(style("\"hoverEvent\":{\"action\":\"show_text\"}").getHoverEvent());
        for (String key : new String[]{"value", "contents"}) {
            HoverEvent hover = style("\"hoverEvent\":{\"action\":\"show_text\",\"" + key + "\":{\"text\":\"b\",\"color\":\"none\"}}").getHoverEvent();
            assertNotNull(hover, key);
            assertEquals("b", hover.getValue(HoverEvent.Action.SHOW_TEXT).getString(), key);
        }
    }

    @Test
    void theOtherReadersFollow() {
        assertNull(RoundCompat.fromJsonLenient("{text:'a',color:'none'}").getStyle().getColor());
        assertNull(RoundCompat.fromJsonLenient("null"));
        assertTrue(new LegacyComponentSerializer.StyleAdapter().deserialize(com.google.gson.JsonParser.parseString("{\"color\":\"none\",\"bold\":true}"), null, null).isBold());
    }

    @Test
    void theOldTextCodecs() {
        var ops = com.mojang.serialization.JsonOps.INSTANCE;
        String text = "{\"text\":\"a\",\"color\":\"none\",\"bold\":true}";
        var tree = MiddleCompat.componentCodec().parse(ops, com.google.gson.JsonParser.parseString(text)).getOrThrow();
        assertNull(tree.getStyle().getColor());
        assertTrue(tree.getStyle().isBold());
        var flat = MiddleCompat.flatComponentCodec().parse(ops, new com.google.gson.JsonPrimitive(text)).getOrThrow();
        assertNull(flat.getStyle().getColor());
        // no text at all is still an error, and what is written stays the game's own form
        assertTrue(MiddleCompat.componentCodec().parse(ops, com.google.gson.JsonParser.parseString("{\"color\":\"none\"}")).isError());
        assertTrue(MiddleCompat.flatComponentCodec().parse(ops, new com.google.gson.JsonPrimitive("{")).isError());
        assertEquals(net.minecraft.network.chat.ComponentSerialization.CODEC.encodeStart(ops, tree).getOrThrow(),
                MiddleCompat.componentCodec().encodeStart(ops, tree).getOrThrow());
    }

    @Test
    void aBadFontIdIsStillRefused() {
        org.junit.jupiter.api.Assertions.assertThrows(com.google.gson.JsonParseException.class, () -> style("\"font\":\"Not An Id\""));
    }
}
