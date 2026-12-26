package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.resource.LegacyResourceConverter;

/** A 1.8.9 sounds.json names its own mod's files without a namespace (MrCrayFish's Furniture, #705), though the jar is hosted as 1.12.2. */
class BareSoundNames189Test {
    private static String firstSound(LegacyVersion version, LegacyVersion source) {
        LegacyResourceConverter converter = new LegacyResourceConverter().bareSoundsAreVanilla(LegacyJarTransformer.bareSoundsAreVanilla(version, source));
        converter.accept("assets/cfm/sounds.json", "{\"doorbell\":{\"category\":\"master\",\"sounds\":[{\"name\":\"doorbell\",\"stream\":false}]}}".getBytes(StandardCharsets.UTF_8));
        String json = new String(converter.finish().get("assets/cfm/sounds.json"), StandardCharsets.UTF_8);
        return JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("doorbell").getAsJsonArray("sounds").get(0).getAsJsonObject().get("name").getAsString();
    }

    @Test void aBareNameIsTheModsOwnUpTo189() {
        assertEquals("cfm:doorbell", firstSound(LegacyVersion.V1_12_2, LegacyVersion.V1_8_9));
        assertEquals("cfm:doorbell", firstSound(LegacyVersion.V1_7_10, null));
    }

    @Test void aBareNameIsVanillasFrom19() {
        assertEquals("minecraft:doorbell", firstSound(LegacyVersion.V1_12_2, null));
        assertEquals("minecraft:doorbell", firstSound(LegacyVersion.V1_12_2, LegacyVersion.V1_9_4));
        assertTrue(LegacyJarTransformer.bareSoundsAreVanilla(LegacyVersion.V1_20_1, LegacyVersion.V1_14_4));
        assertFalse(LegacyJarTransformer.bareSoundsAreVanilla(LegacyVersion.V1_7_10, LegacyVersion.V1_7_2));
    }
}
