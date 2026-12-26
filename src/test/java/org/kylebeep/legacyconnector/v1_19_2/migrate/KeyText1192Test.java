package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.serialization.JsonOps;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_18_2.migrate.LegacyKeybindComponent1182;

/** An old mod's text that names a key is saved and compared as the game's own; without the game's keys it reads the same. */
class KeyText1192Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void itIsTheGamesOwnKindEverywhereElse() {
        Component game = Component.keybind("key.jump");
        for (Component old : new Component[] {KeyText1192.keybind("key.jump"), new LegacyKeybindComponent1182("key.jump")}) {
            assertEquals(game.getString(), old.getString());
            assertEquals(game.getContents(), old.getContents());
            assertEquals(ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, game).getOrThrow(),
                    ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, old).getOrThrow());
        }
        assertEquals(game.getString(), new LegacyKeybindComponent1182("key.jump").getNestedComponent().getString());
    }

    @Test
    void aKeyAddedLaterIsFound() {
        KeyMapping first = new KeyMapping("lc.test.first", 74, "lc.test"), later = new KeyMapping("lc.test.later", 75, "lc.test");
        KeyMapping[] keys = {first};
        assertSame(first, KeyNames1192.byName(keys).get("lc.test.first"));
        assertSame(KeyNames1192.byName(keys), KeyNames1192.byName(keys));
        assertNull(KeyNames1192.byName(keys).get("lc.test.later"));
        assertSame(later, KeyNames1192.byName(new KeyMapping[] {first, later}).get("lc.test.later"));
    }
}
