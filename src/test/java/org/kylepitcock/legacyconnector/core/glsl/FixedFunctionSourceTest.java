package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** The generated fixed-function programs: one vertex stage per attribute set, a shader definition that names exactly what the two stages read. */
class FixedFunctionSourceTest {
    private static final Pattern UNIFORM = Pattern.compile("(?m)^uniform\\s+\\w+\\s+(\\w+)\\s*;");

    private static String fragment() throws Exception {
        return fragment("legacy_ff");
    }

    private static String fragment(String name) throws Exception {
        try (InputStream in = FixedFunctionSourceTest.class.getResourceAsStream("/assets/legacyconnector/shaders/core/" + name + ".fsh")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Set<String> declared(String source) {
        Set<String> out = new TreeSet<>();
        Matcher m = UNIFORM.matcher(source);
        while (m.find()) out.add(m.group(1));
        return out;
    }

    @Test
    void attributesComeFromTheFormatsNames() {
        assertNull(FixedFunctionSource.Attributes.of(List.of("Color", "UV0")), "nothing to draw without a position");
        FixedFunctionSource.Attributes entity = FixedFunctionSource.Attributes.of(List.of("Position", "Color", "UV0", "UV1", "UV2", "Normal"));
        assertEquals(new FixedFunctionSource.Attributes(true, true, true, true, true), entity);
        assertEquals("pctoln", entity.signature());
        FixedFunctionSource.Attributes custom = FixedFunctionSource.Attributes.of(List.of("Position", "Padding", "Color"));
        assertEquals(new FixedFunctionSource.Attributes(true, false, false, false, false), custom, "names the programs do not read are left out");
        assertFalse(custom.shaded());
    }

    /**
     * GL fogged in eye space: a vertex the model-view placed (a 1.16 display list in world coordinates under glTranslate(-camera)) is fogged by
     * its distance from the eye, not from the origin. The eye position brought to world axes by the camera rotation is the camera-relative
     * position the core shaders measure.
     */
    @Test
    void fogIsMeasuredFromTheEye() {
        String v = FixedFunctionSource.vertex(FixedFunctionSource.Attributes.of(List.of("Position", "Color")));
        assertTrue(v.contains("fog_distance((LegacyEyeToWorld * vec4(eye.xyz, 0.0)).xyz, FogShape)"), v);
        assertFalse(v.contains("fog_distance(Position"), "the model-space position is not the eye distance");

        org.joml.Quaternionf camera = new org.joml.Quaternionf().rotationYXZ((float) Math.PI, -1.0F, 0.0F).rotateY(0.3F);
        org.joml.Vector3f cam = new org.joml.Vector3f(0.5F, 150.62F, 0.5F);
        org.joml.Matrix4f view = new org.joml.Matrix4f().rotation(camera.conjugate(new org.joml.Quaternionf()));
        org.joml.Matrix4f modelView = new org.joml.Matrix4f(view).translate(-cam.x, -cam.y, -cam.z); // the list's glTranslated(-camera)
        org.joml.Vector3f world = new org.joml.Vector3f(-9.99F, 149.0F, 10.01F);
        org.joml.Vector4f eye = modelView.transform(new org.joml.Vector4f(world, 1.0F));
        org.joml.Vector4f back = new org.joml.Matrix4f().rotation(camera).transform(new org.joml.Vector4f(eye.x, eye.y, eye.z, 0.0F));
        org.joml.Vector3f relative = new org.joml.Vector3f(world).sub(cam);
        assertEquals(relative.x, back.x, 1.0E-3F);
        assertEquals(relative.y, back.y, 1.0E-3F);
        assertEquals(relative.z, back.z, 1.0E-3F);
    }

    @Test
    void entityProgramIsLitLightmappedAndOverlaidBySwitches() {
        String v = FixedFunctionSource.vertex(FixedFunctionSource.Attributes.of(List.of("Position", "Color", "UV0", "UV1", "UV2", "Normal")));
        assertTrue(v.startsWith("#version 150\n"), v);
        assertTrue(v.contains("#moj_import <light.glsl>"), v);
        assertTrue(v.contains("vertexColor = LegacyShading.x > 0.5 ? legacy_light(Normal, Color) : Color;"), v);
        assertTrue(v.contains("lightMapUV = LegacyShading.y > 0.5 ? (vec2(UV2) + 8.0) / 256.0 : vec2(-1.0);"), "the lightmap is sampled per fragment");
        assertFalse(v.contains("texelFetch(Sampler2"), v);
        assertTrue(v.contains("overlayColor = LegacyShading.z > 0.5 ? texelFetch(Sampler1, UV1, 0) : vec4(1.0);"), v);
        assertTrue(v.contains("texProj = LegacyTexA * vec4(UV0, 0.0, 1.0) + LegacyTexB * vec4(Position, 1.0);"), v);
    }

    @Test
    void missingAttributesMeanWhatGlDidWithoutThem() {
        String v = FixedFunctionSource.vertex(FixedFunctionSource.Attributes.of(List.of("Position", "UV2")));
        assertFalse(v.contains("in vec4 Color"), v);
        assertFalse(v.contains("light.glsl"), v);
        assertTrue(v.contains("vertexColor = vec4(1.0);"), "white: the shader colour still applies");
        // GL's current texture coordinate (0, 0, 0, 1), which generated coordinates replace
        assertTrue(v.contains("texProj = LegacyTexA * vec4(0.0, 0.0, 0.0, 1.0) + LegacyTexB * vec4(Position, 1.0);"), v);
        assertTrue(v.contains("overlayColor = vec4(1.0);"), v);
        assertTrue(v.contains("lightMapUV = LegacyShading.y > 0.5"), v);
        String noLightmap = FixedFunctionSource.vertex(FixedFunctionSource.Attributes.of(List.of("Position", "Color")));
        assertTrue(noLightmap.contains("lightMapUV = vec2(-1.0);"), "no lightmap coordinate: no lightmap");
    }

    /** For every attribute set: the JSON lists exactly the uniforms and samplers the generated vertex stage and the shared fragment stage declare. */
    @Test
    void definitionNamesExactlyWhatTheStagesRead() throws Exception {
        String fragment = fragment();
        String[] names = {"Color", "UV0", "UV1", "UV2", "Normal"};
        for (int mask = 0; mask < 32; mask++) {
            List<String> attrs = new ArrayList<>(List.of("Position"));
            for (int i = 0; i < names.length; i++) if ((mask & (1 << i)) != 0) attrs.add(names[i]);
            FixedFunctionSource.Attributes a = FixedFunctionSource.Attributes.of(attrs);
            Set<String> wanted = declared(FixedFunctionSource.vertex(a));
            wanted.addAll(declared(fragment));
            JsonObject json = JsonParser.parseString(FixedFunctionSource.json("legacyconnector:x", a)).getAsJsonObject();
            assertEquals("legacyconnector:legacy_ff", json.get("fragment").getAsString());
            Set<String> listed = new TreeSet<>();
            for (JsonElement e : json.getAsJsonArray("uniforms")) listed.add(e.getAsJsonObject().get("name").getAsString());
            for (JsonElement e : json.getAsJsonArray("samplers")) listed.add(e.getAsJsonObject().get("name").getAsString());
            assertEquals(wanted, listed, "attributes " + attrs);
        }
    }

    /**
     * A format whose UV1/UV2 hold float coordinates (Xaero's POSITION_TEX_TEX_TEX) has texture coordinate sets for units 1 and 2: the multi-texture
     * program reads them as vec2 through the units' texture matrices, samples Sampler0-2 in unit order, and names exactly what its stages read.
     */
    @Test
    void floatCoordinateSetsMakeTheMultiTextureProgram() throws Exception {
        FixedFunctionSource.Attributes xaero = FixedFunctionSource.Attributes.of(List.of("Position", "UV0", "UV1", "UV2"), true, true);
        assertTrue(xaero.multi() && xaero.tex1() && xaero.tex2() && !xaero.uv1() && !xaero.uv2(), xaero.toString());
        String v = FixedFunctionSource.vertex(xaero);
        assertTrue(v.contains("in vec2 UV1;") && v.contains("in vec2 UV2;") && !v.contains("ivec2"), v);
        assertTrue(v.contains("texProj1 = LegacyTex1 * vec4(UV1, 0.0, 1.0);") && v.contains("texProj2 = LegacyTex2 * vec4(UV2, 0.0, 1.0);"), v);
        String fragment = fragment("legacy_ff_multi");
        String[] names = {"Color", "UV1", "UV2", "Normal"};
        for (int mask = 0; mask < 16; mask++) {
            List<String> attrs = new ArrayList<>(List.of("Position", "UV0"));
            for (int i = 0; i < names.length; i++) if ((mask & (1 << i)) != 0) attrs.add(names[i]);
            FixedFunctionSource.Attributes a = FixedFunctionSource.Attributes.of(attrs, true, true);
            if (!a.multi()) continue;
            Set<String> wanted = declared(FixedFunctionSource.vertex(a));
            wanted.addAll(declared(fragment));
            JsonObject json = JsonParser.parseString(FixedFunctionSource.json("legacyconnector:x", a)).getAsJsonObject();
            assertEquals("legacyconnector:legacy_ff_multi", json.get("fragment").getAsString());
            List<String> samplers = new ArrayList<>();
            for (JsonElement e : json.getAsJsonArray("samplers")) samplers.add(e.getAsJsonObject().get("name").getAsString());
            assertEquals(List.of("Sampler0", "Sampler1", "Sampler2"), samplers, "a sampler's unit is its place in the list");
            Set<String> listed = new TreeSet<>(samplers);
            for (JsonElement e : json.getAsJsonArray("uniforms")) listed.add(e.getAsJsonObject().get("name").getAsString());
            assertEquals(wanted, listed, "attributes " + attrs);
        }
        // int UV1/UV2 stay the overlay and the lightmap
        FixedFunctionSource.Attributes entity = FixedFunctionSource.Attributes.of(List.of("Position", "Color", "UV0", "UV1", "UV2", "Normal"), false, false);
        assertFalse(entity.multi());
        assertEquals(FixedFunctionSource.Attributes.of(List.of("Position", "Color", "UV0", "UV1", "UV2", "Normal")), entity);
    }

    /** GL's lighting with the game's lights as legacy code left them; the json defaults are the game's own (minecraft_mix_light's 0.6 and 0.4). */
    @Test
    void lightingReadsTheGameLights() {
        FixedFunctionSource.Attributes a = FixedFunctionSource.Attributes.of(List.of("Position", "Color", "UV0", "Normal"));
        String v = FixedFunctionSource.vertex(a);
        assertTrue(v.contains("vertexColor = LegacyShading.x > 0.5 ? legacy_light(Normal, Color) : Color;"), v);
        assertTrue(v.contains("vec3 lit = LegacyLightAmbient + LegacyLight0.rgb * max(0.0, dot(l0, normal))"), v);
        String json = FixedFunctionSource.json("legacyconnector:x", a);
        assertTrue(json.contains("\"name\":\"LegacyLight1\""), json);
        assertTrue(json.contains("[0.6,0.6,0.6,0]"), json);
        assertTrue(json.contains("[0.4,0.4,0.4]"), json);
    }
}
