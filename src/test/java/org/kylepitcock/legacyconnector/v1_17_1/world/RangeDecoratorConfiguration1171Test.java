package org.kylepitcock.legacyconnector.v1_17_1.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The range configuration's codec reads 1.17's height and 1.16's numbers, and writes each in the form it was made in. */
class RangeDecoratorConfiguration1171Test {
    @BeforeAll
    static void boot() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aSixteenConfigurationKeepsItsNumbers() {
        JsonObject json = JsonParser.parseString("{\"bottom_offset\": 4, \"top_offset\": 0, \"maximum\": 0}").getAsJsonObject();
        RangeDecoratorConfiguration1171 c = RangeDecoratorConfiguration1171.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(4, c.bottomOffset);
        assertEquals(0, c.topOffset);
        assertEquals(0, c.maximum);
        JsonObject out = RangeDecoratorConfiguration1171.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow().getAsJsonObject();
        assertEquals(4, out.get("bottom_offset").getAsInt());
        assertTrue(!out.has("height"));
    }

    @Test
    void aSeventeenConfigurationKeepsItsHeight() {
        JsonObject json = JsonParser.parseString("{\"height\": {\"type\": \"minecraft:uniform\", \"min_inclusive\": {\"absolute\": 5}, "
                + "\"max_inclusive\": {\"absolute\": 20}}}").getAsJsonObject();
        RangeDecoratorConfiguration1171 c = RangeDecoratorConfiguration1171.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(-1, c.bottomOffset);
        JsonObject out = RangeDecoratorConfiguration1171.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow().getAsJsonObject();
        assertTrue(out.has("height"));
    }
}
