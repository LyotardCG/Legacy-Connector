package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** A blockstate or model text with names a mod fills in at run time (GregTech's frames and ores): the mod reads it as it was written. */
class TemplateFilesTest {
    private static final String TEMPLATE = "{\"forge_marker\": 1, \"defaults\": {\"model\": \"m:cube\", \"textures\": {\"side\": \"$TEXTURE$\", \"end\": \"$TEXTURE_TOP$\"}}}";

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void theModsOwnReadGetsTheTextAsItWasWritten() throws Exception {
        var converter = new LegacyResourceConverter();
        converter.accept("assets/m/blockstates/auto/frame.json", bytes(TEMPLATE));
        var out = converter.finish();
        assertArrayEquals(bytes(TEMPLATE), out.get(LegacyResourceConverter.RAW_ROOT + "assets/m/blockstates/auto/frame.json"));
        assertTrue(out.containsKey("assets/m/blockstates/auto/frame.json"));
    }

    @Test
    void otherFilesAreNotKeptTwice() throws Exception {
        assertFalse(LegacyResourceConverter.isTemplate(bytes("{\"parent\": \"m:item/internal/x$from_item(m:x)\"}")));
        var converter = new LegacyResourceConverter();
        converter.accept("assets/m/blockstates/plain.json", bytes("{\"variants\": {\"normal\": {\"model\": \"m:Cube\"}}}"));
        assertFalse(converter.finish().containsKey(LegacyResourceConverter.RAW_ROOT + "assets/m/blockstates/plain.json"));
    }
}
