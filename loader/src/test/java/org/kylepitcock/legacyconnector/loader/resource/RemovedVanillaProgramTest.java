package org.kylepitcock.legacyconnector.loader.resource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A mod core shader naming a vanilla program 1.21.1 dropped (position_color_tex) gets its own copy of that program. */
class RemovedVanillaProgramTest {
    @Test
    void vertexStageIsRedirectedAndSourcesAdded() {
        String json = "{\"vertex\": \"position_color_tex\", \"fragment\": \"botania:halo\", \"attributes\": [\"Position\"]}";
        List<DataConverter1201.Out> outs = DataConverter1201.convert("assets/botania/shaders/core/halo.json", json.getBytes(StandardCharsets.UTF_8),
                new DataConverter1201.Stats());
        assertEquals(3, outs.size());
        assertTrue(new String(outs.get(0).data(), StandardCharsets.UTF_8).contains("\"vertex\": \"botania:position_color_tex\""));
        assertEquals("assets/botania/shaders/core/position_color_tex.vsh", outs.get(1).path());
        assertEquals("assets/botania/shaders/core/position_color_tex.fsh", outs.get(2).path());
    }

    @Test
    void ordinaryProgramsAreUntouched() {
        assertNull(LegacyShaderConverter.restoreRemovedVanillaPrograms("m", "assets/m/shaders/core/a.json",
                "{\"vertex\":\"position_tex_color\",\"fragment\":\"m:a\"}".getBytes(StandardCharsets.UTF_8)));
    }
}
