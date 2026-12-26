package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.EnchantmentWorld;
import org.kylebeep.legacyconnector.core.commands.ParsedLines;

/** What an item list of 1.14.4 to 1.20.1 sends in cheat mode, read by the game's own parser. */
class GiveLines1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void enterWorld() {
        new EnchantmentWorld("minecraft:sharpness").join();
    }

    @AfterEach
    void leaveWorld() {
        EnchantmentWorld.leave();
    }

    private static String now(String old) {
        String line = GiveLines1201.now(old);
        assertNull(new ParsedLines(MigrateContext.registries()).error(line), line);
        return line;
    }

    @Test
    void theTagBecomesComponents() {
        assertEquals("give Bob minecraft:diamond_sword[minecraft:damage=3] 1", now("give Bob minecraft:diamond_sword{Damage:3} 1"));
        String sword = now("give @p[name=\"a b\", distance=..5] diamond_sword{Enchantments:[{id:\"minecraft:sharpness\",lvl:2s}],own:{text:\"} 1\"}} 2");
        assertTrue(sword.startsWith("give @p[name=\"a b\", distance=..5] minecraft:diamond_sword["), sword);
        assertTrue(sword.contains("sharpness") && sword.contains("own") && sword.endsWith("] 2"), sword);
    }

    @Test
    void theRestStays() {
        for (String s : new String[] {"give Bob minecraft:stone 64", "give Bob minecraft:diamond_sword[damage=3] 1", "time set day", "summon minecraft:pig ~ ~ ~ {NoAI:1b}"})
            assertEquals(s, now(s));
        for (String s : new String[] {"give Bob no:thing{a:1} 1", "give Bob minecraft:stone{a:", "give {", "givex Bob stone{a:1}"}) assertEquals(s, GiveLines1201.now(s));
    }
}
