package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Hand-written criteria shaped like those of 1.14.4 to 1.18.2 jars: the place they name is a condition on the player afterwards. */
class OldLocationTriggers1182Test {
    private static final String PATH = "data/m/advancements/a.json";

    private static JsonElement json(String s) {
        return JsonParser.parseString(s);
    }

    private static JsonElement conditions(String source, String trigger, String conditions) {
        byte[] in = ("{\"criteria\": {\"c\": {\"trigger\": \"" + trigger + "\", \"conditions\": " + conditions + "}}}").getBytes(StandardCharsets.UTF_8);
        byte[] out = OldLocationTriggers1182.convertAll(Map.of(PATH, in), source, new DataConverter1201.Stats()).get(PATH);
        JsonObject root = json(new String(out, StandardCharsets.UTF_8)).getAsJsonObject();
        return root.getAsJsonObject("criteria").getAsJsonObject("c").get("conditions");
    }

    @Test
    void aBiomeOrFeatureWrittenDirectlyIsTheLayersCondition() {
        assertEquals(json("""
                {"player": [{"condition": "legacyconnector:old_place", "biome": "minecraft:windswept_hills"}]}"""),
                conditions("1.14.4", "minecraft:location", "{\"biome\": \"minecraft:mountains\"}"));
        assertEquals(json("""
                {"player": [{"condition": "legacyconnector:old_place", "feature": "m:tower"}]}"""),
                conditions("1.16.5", "location", "{\"feature\": \"m:tower\"}"));
        assertEquals(json("""
                {"player": [{"condition": "legacyconnector:old_place", "structure": "m:tower"}]}"""),
                conditions("1.18.2", "minecraft:slept_in_bed", "{\"location\": {\"feature\": \"m:tower\"}}"));
    }

    @Test
    void theRestOfThePlaceIsAnEntityPredicateNextToThePlayersOwn() {
        assertEquals(json("""
                {"player": [
                  {"condition": "minecraft:time_check", "value": {"min": 13000}, "period": 24000},
                  {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"location": {"position": {"y": {"max": 40}}, "dimension": "m:sky"}}},
                  {"condition": "legacyconnector:old_place", "feature": "village"}]}"""),
                conditions("1.16.5", "minecraft:location", """
                {"player": [{"condition": "minecraft:time_check", "value": {"min": 13000}, "period": 24000}],
                 "location": {"feature": "village", "position": {"y": {"max": 40}}, "dimension": "m:sky"}}"""));
        assertEquals(json("""
                {"player": [{"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"flags": {"is_on_fire": true}}}]}"""),
                conditions("1.18.2", "minecraft:location", "{\"player\": {\"flags\": {\"is_on_fire\": true}}}"));
    }

    @Test
    void whatTheVersionDidNotReadStaysUnread() {
        // 1.15.2 had neither "location" nor "player" there, 1.14.4 no light: those criteria were granted at once
        assertEquals(json("{}"), conditions("1.15.2", "minecraft:location", "{\"location\": {\"biome\": \"m:x\"}, \"player\": {}}"));
        assertEquals(json("{}"), conditions("1.14.4", "minecraft:location", "{\"light\": {\"light\": {\"max\": 3}}}"));
        // and an object under "location" hides what is written next to it
        assertEquals(json("""
                {"player": [{"condition": "legacyconnector:old_place", "biome": "m:x"}]}"""),
                conditions("1.16.5", "minecraft:location", "{\"location\": {\"biome\": \"m:x\"}, \"feature\": \"village\"}"));
    }

    @Test
    void otherTriggersAndEmptyConditionsStay() {
        byte[] in = "{\"criteria\": {\"c\": {\"trigger\": \"minecraft:tick\", \"conditions\": {\"biome\": \"m:x\"}}, \"d\": {\"trigger\": \"location\"}}}"
                .getBytes(StandardCharsets.UTF_8);
        assertSame(in, OldLocationTriggers1182.convertAll(Map.of(PATH, in), "1.16.5", new DataConverter1201.Stats()).get(PATH));
    }

    @Test
    void theLaterConversionKeepsTheCondition() {
        byte[] in = """
                {"criteria": {"c": {"trigger": "minecraft:location", "conditions": {"feature": "minecraft:village", "biome": "m:x",
                 "block": {"tag": "minecraft:beds"}}}}}""".getBytes(StandardCharsets.UTF_8);
        Map<String, byte[]> first = OldLocationTriggers1182.convertAll(Map.of(PATH, in), "1.16.5", new DataConverter1201.Stats());
        byte[] out = DataConverter1201.convertAll(first, new DataConverter1201.Stats()).get("data/m/advancement/a.json");
        assertEquals(json("""
                {"player": [
                  {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"location": {"block": {"blocks": "#minecraft:beds"}}}},
                  {"condition": "legacyconnector:old_place", "biome": "m:x", "feature": "minecraft:village"}]}"""),
                json(new String(out, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("criteria").getAsJsonObject("c").get("conditions"));
    }
}
