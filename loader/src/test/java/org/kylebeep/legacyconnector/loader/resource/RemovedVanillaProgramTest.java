package org.kylebeep.legacyconnector.loader.resource;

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

    /** 1.18.2 and 1.19.2 had block and new_entity too; a mod's fragment stage links only when the vertex stage has the outputs it reads. */
    @Test
    void blockAndEntityStagesOf1192AreRestoredWithTheirOutputs() {
        String json = "{\"vertex\": \"minecraft:new_entity\", \"fragment\": \"m:pixels\"}";
        List<DataConverter1201.Out> outs = DataConverter1201.convert("assets/m/shaders/core/pixels.json", json.getBytes(StandardCharsets.UTF_8),
                new DataConverter1201.Stats());
        assertEquals(3, outs.size());
        String program = new String(outs.get(0).data(), StandardCharsets.UTF_8);
        assertTrue(program.contains("\"vertex\": \"m:new_entity\"") && program.contains("\"fragment\": \"m:pixels\""), program);
        assertEquals("assets/m/shaders/core/new_entity.vsh", outs.get(1).path());
        String vertex = new String(outs.get(1).data(), StandardCharsets.UTF_8);
        for (String line : List.of("in vec2 UV1;", "in vec2 UV2;", "out vec4 vertexColor;", "out vec2 texCoord0;", "out vec2 texCoord1;",
                "out vec2 texCoord2;", "out vec4 normal;")) {
            assertTrue(vertex.contains(line), line);
        }
        var block = LegacyShaderConverter.restoreRemovedVanillaPrograms("m", "assets/m/shaders/core/b.json",
                "{\"vertex\":\"block\",\"fragment\":\"block\"}".getBytes(StandardCharsets.UTF_8));
        assertEquals(3, block.size());
        String fragment = new String(block.get(2).data(), StandardCharsets.UTF_8);
        assertTrue(fragment.contains("in vec4 normal;") && !fragment.contains("texCoord1") && !fragment.contains("discard"), fragment);
    }
}
