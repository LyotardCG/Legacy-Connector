package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.junit.jupiter.api.Test;

/**
 * {@link ComponentTests1182}: 1.16-1.18 component class tests and casts decide by what the component holds, so the game's own components (a title
 * screen button's {@code Component.translatable("menu.online")}) answer as the old classes did.
 */
class ComponentTests1182Test {
    @Test
    void theGamesComponentsAnswerByTheirContents() {
        MutableComponent online = Component.translatable("menu.online");
        assertTrue(ComponentTests1182.isTranslatable(online));
        assertFalse(ComponentTests1182.isText(online));
        assertTrue(ComponentTests1182.isText(Component.literal("x")));
        assertTrue(ComponentTests1182.isKeybind(Component.keybind("key.jump")));
        assertFalse(ComponentTests1182.isTranslatable(null));
        assertFalse(ComponentTests1182.isTranslatable("menu.online"));
    }

    @Test
    void aCastGivesAStandInWithTheSameKeyStyleAndSiblings() {
        MutableComponent online = Component.translatable("menu.online", 3).withStyle(ChatFormatting.RED).append("!");
        LegacyTranslatableComponent1182 cast = ComponentTests1182.asTranslatable(online);
        assertEquals("menu.online", cast.getKey());
        assertEquals(3, cast.getArgs()[0]);
        assertEquals(online.getStyle(), cast.getStyle());
        assertEquals(online.getSiblings(), cast.getSiblings());
        assertEquals(online, cast);
        assertEquals("x", ComponentTests1182.asText(Component.literal("x")).getText());
        assertEquals("key.jump", ComponentTests1182.asKeybind(Component.keybind("key.jump")).getName());
    }

    @Test
    void aStandInAndNullCastToThemselvesAndOthersThrow() {
        LegacyTranslatableComponent1182 own = new LegacyTranslatableComponent1182("a");
        assertSame(own, ComponentTests1182.asTranslatable(own));
        assertNull(ComponentTests1182.asTranslatable(null));
        assertThrows(ClassCastException.class, () -> ComponentTests1182.asTranslatable(Component.literal("x")));
        assertThrows(ClassCastException.class, () -> ComponentTests1182.asText("x"));
    }
}
