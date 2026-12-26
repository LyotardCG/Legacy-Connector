package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** Item variants of a Forge blockstate file whose name only starts with "inventory" (a mod's sapling items: one per kind of tree). */
class InventoryVariants1122Test {
    private static final JsonObject FILE = JsonParser.parseString("""
            {"forge_marker": 1, "defaults": {"model": "minecraft:cross", "transform": "forge:default-item"},
             "variants": {
               "inventory": [{"model": "example:own", "textures": {"layer0": "example:blocks/own"}}],
               "inventory_oak": [{"model": "builtin/generated", "textures": {"layer0": "example:blocks/sapling_oak"}}],
               "kind": {"oak": {"textures": {"cross": "example:blocks/sapling_oak"}}}}}""").getAsJsonObject();

    @Test
    void aNamedVariantReplacesTheDefaults() {
        JsonObject alt = Assets1122.merged(FILE, "inventory_oak");
        assertEquals("builtin/generated", alt.get("model").getAsString());
        assertEquals("example:blocks/sapling_oak", alt.getAsJsonObject("textures").get("layer0").getAsString());
    }

    @Test
    void aBlocksVariantsStillLeaveTheItemsOwnAlone() {
        assertEquals("minecraft:cross", Assets1122.merged(FILE, "inventory").get("model").getAsString());
        assertEquals("minecraft:cross", Assets1122.merged(FILE, "normal").get("model").getAsString());
    }

    @Test
    void onlyTheItemsOwnVariantCounts() {
        for (String own : new String[] {"inventory", "inventory,type=blast_furnace", "type=blast_furnace,inventory"}) assertTrue(Assets1122.isInventory(own), own);
        for (String other : new String[] {"inventory_oak", "kind=inventory_oak", "normal"}) assertFalse(Assets1122.isInventory(other), other);
    }
}
