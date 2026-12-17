package org.kylepitcock.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Fixtures follow the Neo Tinkers' 1.21.1 documents (cobalt and iron materials, cobalt casting) and Tinkers' Construct 1.12.2 values. */
class FoundryData1122Test {
    @BeforeEach
    void neoTinkers() {
        FoundryData1710.NS = "tconstruct";
    }

    @AfterEach
    void reset() {
        FoundryData1710.NS = "modernfoundry";
    }

    @Test
    void paths() {
        assertEquals("dark_matter", FoundryData1122.path("DarkMatter"));
        assertEquals("tiberium", FoundryData1122.path("tiberium"));
        assertEquals("spectre_ingot", FoundryData1122.path("spectre.ingot"));
        assertEquals("", FoundryData1122.path(null));
    }

    @Test
    void traitsMapToNativeModifiersOrTheStandIn() {
        Set<String> natives = Set.of("magnetic", "cheap", "jagged");
        assertEquals("tconstruct:magnetic", FoundryData1122.traitModifier("magnetic", natives, null));
        assertEquals("tconstruct:cheap", FoundryData1122.traitModifier("cheapskate", natives, null));
        assertNull(FoundryData1122.traitModifier("superheat", natives, null));
        assertEquals("tinkers_legacy_1122:superheat", FoundryData1122.traitModifier("superheat", natives, "tinkers_legacy_1122"));
        // a native modifier wins over the stand-in
        assertEquals("tconstruct:jagged", FoundryData1122.traitModifier("jagged", natives, "tinkers_legacy_1122"));
    }

    @Test
    void levelsFromIdentifiers() {
        assertEquals(new FoundryData1122.Trait("crude", 2), FoundryData1122.splitLevel("crude2"));
        assertEquals(new FoundryData1122.Trait("alien", 1), FoundryData1122.splitLevel("alien"));
        assertEquals(new FoundryData1122.Trait("1337", 1), FoundryData1122.splitLevel("1337"));
    }

    @Test
    void statScales() {
        // fitted on the materials both versions have: iron 4.0 attack is native 2.0, cobalt 12.0 mining speed is native 6.5 (here 6.6)
        assertEquals(2.0f, FoundryData1122.attack(4.0f));
        assertEquals(0.0f, FoundryData1122.attack(2.0f));
        assertEquals(1.0f, FoundryData1122.attack(3.0f), 0.051f);
        assertTrue(Math.abs(FoundryData1122.attack(8.72f) - 3.5f) < 0.6f);
        assertEquals(6.0f, FoundryData1122.miningSpeed(6.0f));
        assertTrue(Math.abs(FoundryData1122.miningSpeed(12.0f) - 6.5f) < 0.2f);
        // iron handle (0.85, +60) is native +0.10; stone (0.5, -50) is native -0.10 (here -0.35: its handle is a bad one in both)
        assertEquals(0.05f, FoundryData1122.handleDurability(new FoundryData1122.Handle(0.85f, 60)), 0.051f);
        assertTrue(FoundryData1122.handleDurability(new FoundryData1122.Handle(0.5f, -50)) < 0);
        assertEquals(0.5f, FoundryData1122.handleDurability(new FoundryData1122.Handle(3f, 900)));
        assertEquals(4, FoundryData1122.tier(9));
        assertEquals(0, FoundryData1122.tier(-1));
    }

    @Test
    void statsDocument() {
        var stats = FoundryData1122.stats(new FoundryData1122.Stats(new FoundryData1122.Head(780, 12f, 4.1f, 4),
                new FoundryData1122.Handle(0.9f, 100), true, new FoundryData1122.Bow(1.5f, 1.4f, 3f), false)).getAsJsonObject("stats");
        JsonObject head = stats.getAsJsonObject("tconstruct:head");
        assertEquals(780, head.get("durability").getAsInt());
        assertEquals("minecraft:netherite", head.get("mining_tier").getAsString());
        assertTrue(stats.has("tconstruct:handle"));
        assertTrue(stats.has("tconstruct:grip"));
        assertEquals(head.get("melee_attack").getAsFloat(), stats.getAsJsonObject("tconstruct:grip").get("melee_damage").getAsFloat());
        assertTrue(stats.has("tconstruct:binding"));
        JsonObject limb = stats.getAsJsonObject("tconstruct:limb");
        assertEquals(780, limb.get("durability").getAsInt());
        assertEquals(0.25f, limb.get("draw_speed").getAsFloat());
        assertEquals(0.2f, limb.get("velocity").getAsFloat(), 0.001f);
        assertFalse(stats.has("tconstruct:bowstring"));
        // a string material: only a bowstring
        var string = FoundryData1122.stats(new FoundryData1122.Stats(null, null, false, null, true)).getAsJsonObject("stats");
        assertEquals(Set.of("tconstruct:bowstring"), string.keySet());
        assertNull(FoundryData1122.stats(new FoundryData1122.Stats(null, null, false, null, false)));
    }

    @Test
    void statTypes() {
        assertEquals("tconstruct:binding", FoundryData1122.statType("extra"));
        assertEquals("tconstruct:limb", FoundryData1122.statType("bow"));
        assertNull(FoundryData1122.statType("default"));
        assertNull(FoundryData1122.statType(null));
    }

    @Test
    void traitsDocument() {
        Map<String, Integer> defaults = new LinkedHashMap<>();
        FoundryData1122.addTrait(defaults, "tconstruct:magnetic", 1);
        FoundryData1122.addTrait(defaults, "tconstruct:magnetic", 2);
        Map<String, Map<String, Integer>> perStat = new LinkedHashMap<>();
        perStat.put("tconstruct:head", new LinkedHashMap<>(Map.of("tinkers_legacy_1122:superheat", 1)));
        perStat.put("tconstruct:handle", new LinkedHashMap<>());
        JsonObject o = FoundryData1122.traits(defaults, perStat);
        assertEquals("[{\"level\":2,\"name\":\"tconstruct:magnetic\"}]", o.get("default").toString());
        assertEquals(Set.of("tconstruct:head"), o.getAsJsonObject("perStat").keySet());
        assertNull(FoundryData1122.traits(Map.of(), Map.of()));
    }

    @Test
    void materialValues() {
        // the native ingot, nugget, block and shard recipes: needed/value 1/1, 9/1, 1/9, 2/1
        assertArrayEquals(new int[] {1, 1}, FoundryData1122.materialValue(1, 144));
        assertArrayEquals(new int[] {9, 1}, FoundryData1122.materialValue(1, 16));
        assertArrayEquals(new int[] {1, 9}, FoundryData1122.materialValue(1, 1296));
        assertArrayEquals(new int[] {2, 1}, FoundryData1122.materialValue(1, 72));
        assertArrayEquals(new int[] {4, 1}, FoundryData1122.materialValue(4, 144));
        assertNull(FoundryData1122.materialValue(0, 144));
        assertNull(FoundryData1122.materialValue(1, 1));
    }

    @Test
    void recipes() {
        JsonObject melt = FoundryData1122.melting("legacyconnector:foundry1122/melting_0", FoundryData1122.tag("c:ingots/tiberium"), "taiga:tiberium_fluid", 144, 3000);
        assertEquals("tconstruct:melting", melt.get("type").getAsString());
        assertEquals(90, melt.getAsJsonObject("result").get("amount").getAsInt());
        assertEquals(FoundryData1122.MAX_TEMPERATURE, melt.get("temperature").getAsInt());
        // the real cobalt block casting: basin, no cast, 810 mB
        JsonObject block = FoundryData1122.casting("x", true, null, false, "tconstruct:molten_cobalt", 1296, FoundryData1122.tag("c:storage_blocks/cobalt"), 194);
        assertEquals("tconstruct:casting_basin", block.get("type").getAsString());
        assertEquals(810, block.getAsJsonObject("fluid").get("amount").getAsInt());
        assertFalse(block.has("cast"));
        JsonObject sand = FoundryData1122.casting("x", false, FoundryData1122.tag("tconstruct:casts/single_use/ingot"), true, "f:f", 144,
                FoundryData1122.item("taiga:tiberium_ingot"), 47);
        assertTrue(sand.get("cast_consumed").getAsBoolean());
        assertEquals("[{\"type\":\"mantle:tag_filled\",\"tag\":\"c:ingots/x\"}]", FoundryData1122.tagFilled("mantle", "c:ingots/x").toString());
        JsonObject entity = FoundryData1122.entityMelting("x", "taiga:blob", "f:f", 144);
        assertEquals("taiga:blob", entity.getAsJsonObject("entity").get("type").getAsString());
        JsonObject fuel = FoundryData1122.fuel("x", "taiga:hot", 80, 3000);
        assertEquals(1500, fuel.get("temperature").getAsInt());
        assertEquals(50, fuel.getAsJsonObject("fluid").get("amount").getAsInt());
        assertEquals("c:storage_blocks/dark_matter", FoundryData1122.commonTag(FoundryData1122.SHAPES.get(2), "DarkMatter"));
    }

    @Test
    void renderInfo() {
        assertEquals("{\"color\":\"FF46ECE7\",\"fallbacks\":[\"metal\"]}", FoundryData1122.renderInfo(0x46ECE7).toString());
    }

    @Test
    void oreNamesByStacks() {
        Map<String, List<String>> byName = new LinkedHashMap<>();
        byName.put("blockTiberium", List.of("b@0"));
        byName.put("crystalTiberium", List.of("i@0"));
        byName.put("ingotTiberium", List.of("i@0"));
        byName.put("empty", List.of());
        var index = FoundryData1122.oreIndex(byName);
        assertEquals(List.of("crystalTiberium", "ingotTiberium"), index.get("i@0"));
        assertEquals("ingotTiberium", FoundryData1122.pickOreName(index.get("i@0")));
        assertEquals("blockTiberium", FoundryData1122.pickOreName(index.get("b@0")));
        assertNull(FoundryData1122.pickOreName(List.of()));
    }

    @Test
    void standInModifierDocument() {
        assertEquals("{\"level_display\":\"tconstruct:default\",\"modules\":[{\"type\":\"tinkers_legacy_1122:legacy_trait\",\"trait\":\"superheat\"}]}",
                FoundryData1710.standInModifier("tinkers_legacy_1122:legacy_trait", "trait", "superheat").toString());
    }
}
