package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** A block its tile entity draws often has a blockstate file that names no model: nothing is missing, so it is no fallback in the report. */
class BlockstateNamesModel1122Test {
    private static boolean names(String json) {
        return Assets1122.namesModel(JsonParser.parseString(json));
    }

    @Test
    void aFileWithOnlyTheMarkerOrDefaultsNamesNone() {
        assertFalse(Assets1122.namesModel(null));
        assertFalse(names("{\"forge_marker\": 1}"));
        assertFalse(names("{\"forge_marker\": 1, \"defaults\": {\"custom\": {\"flip-v\": true}}}"));
        assertFalse(names("{\"variants\": {}}"));
    }

    @Test
    void variantsPartsAndDefaultsDo() {
        assertTrue(names("{\"variants\": {\"normal\": {\"model\": \"mod:a\"}}}"));
        assertTrue(names("{\"variants\": {\"normal\": [{\"model\": \"mod:a\"}]}}"));
        assertTrue(names("{\"multipart\": [{\"apply\": {\"model\": \"mod:a\"}}]}"));
        assertTrue(names("{\"forge_marker\": 1, \"defaults\": {\"model\": \"mod:a.obj\"}, \"variants\": {\"normal\": [{}]}}"));
    }
}
