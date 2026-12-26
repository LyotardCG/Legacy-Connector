package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** ATM7 run s2: Twilight Forest's 1.18.2 disks and leave vines, and dimensions with inline 1.18.2 noise settings, were left out. */
class Worldgen1182Test {
    @Test
    void anOldDiskBecomesAProviderAndABlockPredicate() {
        JsonObject f = JsonParser.parseString("""
                {"type": "minecraft:disk", "config": {"state": {"Name": "minecraft:mycelium", "Properties": {"snowy": "false"}},
                 "radius": {"type": "minecraft:uniform", "value": {"min_inclusive": 3, "max_inclusive": 5}}, "half_height": 0,
                 "targets": [{"Name": "minecraft:grass_block", "Properties": {"snowy": "false"}}, {"Name": "minecraft:grass_block"}, {"Name": "minecraft:dirt"}]}}
                """).getAsJsonObject();
        assertEquals(1, Worldgen1182.convert(f));
        JsonObject c = f.getAsJsonObject("config");
        assertEquals("legacyconnector:disk_1182", f.get("type").getAsString(), "the disk that asks for water");
        assertFalse(c.has("targets"));
        assertEquals("minecraft:mycelium", c.getAsJsonObject("state_provider").getAsJsonObject("fallback").getAsJsonObject("state").get("Name").getAsString());
        assertEquals(0, c.getAsJsonObject("state_provider").getAsJsonArray("rules").size());
        assertEquals("minecraft:matching_blocks", c.getAsJsonObject("target").get("type").getAsString());
        assertEquals(2, c.getAsJsonObject("target").getAsJsonArray("blocks").size(), "1.18.2 matched by block");
        assertEquals(0, c.get("half_height").getAsInt());
        assertEquals(0, Worldgen1182.convert(f), "once");
    }

    /** Twilight Forest's soil patches are a feature of its own with the game's disk configuration; a mod's own configuration of that shape keeps its keys. */
    @Test
    void aModsFeatureWithADisksConfigurationGetsTheNewKeysToo() {
        JsonObject f = JsonParser.parseString("""
                {"type": "mod:blob", "config": {"state": {"Name": "minecraft:mycelium"}, "radius": 4, "half_height": 3, "targets": [{"Name": "minecraft:grass_block"}]}}
                """).getAsJsonObject();
        assertEquals(1, Worldgen1182.convert(f));
        JsonObject c = f.getAsJsonObject("config");
        assertTrue(c.has("state_provider") && c.has("target") && c.has("state") && c.has("targets"), c.toString());
        assertEquals(3, c.get("half_height").getAsInt());
        assertEquals(0, Worldgen1182.convert(f), "once");
        JsonObject other = JsonParser.parseString("{\"type\": \"mod:blob\", \"config\": {\"state\": {}, \"targets\": []}}").getAsJsonObject();
        assertEquals(0, Worldgen1182.convert(other), "not a disk's configuration");
    }

    @Test
    void aSandDiskKeepsItsSandstoneOverAir() {
        JsonObject f = JsonParser.parseString("""
                {"type": "minecraft:disk", "config": {"state": {"Name": "minecraft:sand"}, "radius": 2, "half_height": 2, "targets": [{"Name": "minecraft:dirt"}]}}
                """).getAsJsonObject();
        Worldgen1182.convert(f);
        JsonObject rule = f.getAsJsonObject("config").getAsJsonObject("state_provider").getAsJsonArray("rules").get(0).getAsJsonObject();
        assertEquals("minecraft:sandstone", rule.getAsJsonObject("then").getAsJsonObject("state").get("Name").getAsString());
    }

    /** 1.18.2 put sandstone under any falling block's disk over air: gravel too; a block that does not fall gets no rule. */
    @Test
    void aGravelDiskGetsSandstoneOverAirAndAClayDiskNone() {
        JsonObject gravel = JsonParser.parseString("""
                {"type": "minecraft:disk", "config": {"state": {"Name": "minecraft:gravel"}, "radius": 2, "half_height": 2, "targets": [{"Name": "minecraft:dirt"}]}}
                """).getAsJsonObject();
        Worldgen1182.convert(gravel);
        JsonObject rule = gravel.getAsJsonObject("config").getAsJsonObject("state_provider").getAsJsonArray("rules").get(0).getAsJsonObject();
        assertEquals("minecraft:sandstone", rule.getAsJsonObject("then").getAsJsonObject("state").get("Name").getAsString());
        JsonObject clay = JsonParser.parseString("""
                {"type": "minecraft:disk", "config": {"state": {"Name": "minecraft:clay"}, "radius": 2, "half_height": 2, "targets": [{"Name": "minecraft:dirt"}]}}
                """).getAsJsonObject();
        Worldgen1182.convert(clay);
        assertEquals(0, clay.getAsJsonObject("config").getAsJsonObject("state_provider").getAsJsonArray("rules").size());
    }

    /** 1.18.2's ice patch had the same configuration; a disk of 1.19 and later keeps the game's feature. */
    @Test
    void anIcePatchKeepsItsOwnFeatureAndANewDiskTheGames() {
        JsonObject ice = JsonParser.parseString("""
                {"type": "minecraft:ice_patch", "config": {"state": {"Name": "minecraft:packed_ice"}, "radius": 2, "half_height": 1, "targets": [{"Name": "minecraft:dirt"}]}}
                """).getAsJsonObject();
        assertEquals(1, Worldgen1182.convert(ice));
        assertEquals("legacyconnector:ice_patch_1171", ice.get("type").getAsString());
        assertTrue(ice.getAsJsonObject("config").has("state_provider"));
        JsonObject now = JsonParser.parseString("""
                {"type": "minecraft:disk", "config": {"state_provider": {}, "target": {}, "radius": 2, "half_height": 1}}
                """).getAsJsonObject();
        assertEquals(0, Worldgen1182.convert(now));
        assertEquals("minecraft:disk", now.get("type").getAsString());
    }

    @Test
    void leaveVineGetsTheOldChance() {
        JsonObject d = JsonParser.parseString("{\"decorators\": [{\"type\": \"minecraft:leave_vine\"}]}").getAsJsonObject();
        assertEquals(1, Worldgen1182.convert(d));
        assertEquals(0.25, d.getAsJsonArray("decorators").get(0).getAsJsonObject().get("probability").getAsDouble());
    }

    @Test
    void aDimensionsInlineSettingsAreConverted() {
        JsonObject d = JsonParser.parseString("""
                {"type": "x:t", "generator": {"type": "minecraft:noise", "settings": {"sea_level": 0,
                 "noise": {"min_y": 0, "height": 256, "size_horizontal": 1, "size_vertical": 2}, "noise_router": {"final_density": 0}}}}
                """).getAsJsonObject();
        assertEquals(1, Worldgen1182.convert(d));
        assertTrue(d.getAsJsonObject("generator").getAsJsonObject("settings").has("spawn_target"));
    }
}
