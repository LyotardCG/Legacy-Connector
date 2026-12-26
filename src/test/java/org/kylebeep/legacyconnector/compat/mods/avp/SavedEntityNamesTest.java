package org.kylebeep.legacyconnector.compat.mods.avp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122;

/** #337: a deny list saved while the mod's mobs were registered as minecraft:... names them as avp:... again. */
class SavedEntityNamesTest {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void theModsMobsGetItsIdAndVanillaOnesStay(@TempDir Path config) throws Exception {
        Path file = Files.createDirectories(config.resolve("avp")).resolve("config.json");
        Files.writeString(file, """
                {"general":{"x":null},"biomes":{"list":["minecraft:plains"]},
                 "embryos":{"embryoEntries":[{"gestationPeriod":5,"impregnator":"minecraft:facehugger","hosts":["minecraft:cow"],"adult":"minecraft:drone"}]},
                 "parasites":{"denyList":["minecraft:drone","minecraft:facehugger","minecraft:villager_golem","minecraft:zombie_pigman","minecraft:snowman","minecraft:warden","minecraft:iron_golem","other:mob"]}}""");
        SavedEntityNames.repair(config, Registries1122::isGameEntity);
        assertEquals(JsonParser.parseString("""
                {"general":{"x":null},"biomes":{"list":["minecraft:plains"]},
                 "embryos":{"embryoEntries":[{"gestationPeriod":5,"impregnator":"avp:facehugger","hosts":["minecraft:cow"],"adult":"avp:drone"}]},
                 "parasites":{"denyList":["avp:drone","avp:facehugger","minecraft:villager_golem","minecraft:zombie_pigman","minecraft:snowman","minecraft:warden","minecraft:iron_golem","other:mob"]}}"""),
                JsonParser.parseString(Files.readString(file)));
        assertTrue(Files.readString(file.resolveSibling("config.json.before-repair")).contains("minecraft:facehugger"));
    }

    @Test
    void aListOfTheModsOwnNamesIsNotTouched() {
        assertNull(SavedEntityNames.repaired("{\"parasites\":{\"denyList\":[\"avp:drone\",\"minecraft:bat\"]}}", Registries1122::isGameEntity));
        assertNull(SavedEntityNames.repaired("{\"parasites\":{\"denyList\":[]}}", Registries1122::isGameEntity));
        assertNull(SavedEntityNames.repaired("", Registries1122::isGameEntity));
    }
}
