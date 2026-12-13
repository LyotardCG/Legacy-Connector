package org.kylepitcock.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Texture .mcmeta files that the old lenient reader accepted come out as strict JSON the 1.21 reader takes. */
class LenientMcmetaTest {
    private static JsonObject sanitize(String text) {
        byte[] out = LegacyResourceConverter.sanitizeMcmeta(text.getBytes(StandardCharsets.UTF_8));
        // the strict reader of the modern game: one value, nothing after it
        return JsonParser.parseString(new String(out, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void textAfterTheFirstValueIsDropped() {
        JsonObject root = sanitize("{\"animation\":{\"frametime\":2}}\n}");
        assertEquals(2, root.getAsJsonObject("animation").get("frametime").getAsInt());
    }

    @Test
    void trailingCommasAndCommentsAreAccepted() {
        JsonObject root = sanitize("{ // strobe\n\"animation\":{\"frames\":[0,1,],\"frametime\":1}}");
        assertEquals(2, root.getAsJsonObject("animation").getAsJsonArray("frames").size());
    }

    @Test
    void aByteOrderMarkIsDropped() {
        JsonObject root = sanitize("\uFEFF{\"animation\":{}}");
        assertTrue(root.has("animation"));
    }
}
