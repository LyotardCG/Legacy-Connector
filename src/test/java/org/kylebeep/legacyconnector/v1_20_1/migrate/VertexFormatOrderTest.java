package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every DefaultVertexFormat constant a legacy mod reads must keep the element order it had in the mod's version. A buffer feeds its
 * format's element i to attribute i, and a shader numbers its attributes by the format it was loaded with, so a stand-in that has
 * the same elements in another order draws garbage or nothing (texture coordinates read as colour). This test follows each 1.20.1
 * constant through the forward tables (member renames, field rows with a layer helper, or straight to the host field) and compares
 * the element names in order. 1.18.2 and 1.19.2 have the same formats and reach the host through the 1.20.1 tables.
 */
class VertexFormatOrderTest {
    private static final String OWNER = "com/mojang/blaze3d/vertex/DefaultVertexFormat";
    private static final Path FORWARD = Path.of("loader/src/main/resources/legacyconnector/forward");

    /** The 1.20.1 formats with their attribute names in order (padding is not an attribute). */
    private static final Map<String, List<String>> SOURCE = new LinkedHashMap<>();
    static {
        SOURCE.put("BLIT_SCREEN", List.of("Position", "UV", "Color"));
        SOURCE.put("BLOCK", List.of("Position", "Color", "UV0", "UV2", "Normal"));
        SOURCE.put("NEW_ENTITY", List.of("Position", "Color", "UV0", "UV1", "UV2", "Normal"));
        SOURCE.put("PARTICLE", List.of("Position", "UV0", "Color", "UV2"));
        SOURCE.put("POSITION", List.of("Position"));
        SOURCE.put("POSITION_COLOR", List.of("Position", "Color"));
        SOURCE.put("POSITION_COLOR_NORMAL", List.of("Position", "Color", "Normal"));
        SOURCE.put("POSITION_COLOR_LIGHTMAP", List.of("Position", "Color", "UV2"));
        SOURCE.put("POSITION_TEX", List.of("Position", "UV0"));
        SOURCE.put("POSITION_COLOR_TEX", List.of("Position", "Color", "UV0"));
        SOURCE.put("POSITION_TEX_COLOR", List.of("Position", "UV0", "Color"));
        SOURCE.put("POSITION_COLOR_TEX_LIGHTMAP", List.of("Position", "Color", "UV0", "UV2"));
        SOURCE.put("POSITION_TEX_LIGHTMAP_COLOR", List.of("Position", "UV0", "UV2", "Color"));
        SOURCE.put("POSITION_TEX_COLOR_NORMAL", List.of("Position", "UV0", "Color", "Normal"));
    }

    /**
     * Formats of older versions that 1.15+ removed, stood in by the 1.21.1 format with the same elements, else by the largest one whose elements the old
     * writes still fill (a buffer drops a write for an element its format lacks; forward/1.14.4/mc-fields.tsv, {@code Vf1144}). Expected host order.
     */
    private static final Map<String, List<String>> OLDER = new LinkedHashMap<>();
    static {
        OLDER.put("BLOCK_NORMALS", List.of("Position", "UV0", "Color", "Normal"));
        OLDER.put("ENTITY", List.of("Position", "UV0"));
        OLDER.put("POSITION_TEX_NORMAL", List.of("Position", "UV0"));
        OLDER.put("POSITION_TEX2_COLOR", List.of("Position", "UV0", "UV2", "Color"));
        OLDER.put("POSITION_NORMAL", List.of("Position"));
    }

    @Test
    void olderFormatsReachTheirStandIn() throws Exception {
        Map<String, String[]> fieldRows = rows("mc-fields.tsv", 6);
        for (var e : OLDER.entrySet()) {
            String[] row = fieldRows.get(e.getKey());
            assertNotNull(row, e.getKey());
            String helper = row[5];
            int dot = helper.lastIndexOf('.');
            Class<?> c = Class.forName(helper.substring(0, dot).replace('/', '.'));
            VertexFormat host = (VertexFormat) c.getMethod(helper.substring(dot + 1)).invoke(null);
            assertEquals(e.getValue(), host.getElementAttributeNames(), e.getKey());
        }
    }

    /** Formats whose host field differs from 1.20.1 and that no row translates, with the host order. None: every 1.20.1 format keeps its order. */
    private static final Map<String, List<String>> KNOWN_HOST_CHANGES = Map.of();

    @Test
    void everyLegacyFormatKeepsItsElementOrder() throws Exception {
        Map<String, String[]> fieldRows = rows("mc-fields.tsv", 6);
        Map<String, String[]> memberRows = rows("mc-members.tsv", 4);
        for (var e : SOURCE.entrySet()) {
            String name = e.getKey();
            VertexFormat host = resolve(name, fieldRows.get(name), memberRows.get(name));
            assertNotNull(host, name);
            List<String> want = KNOWN_HOST_CHANGES.getOrDefault(name, e.getValue());
            assertEquals(want, host.getElementAttributeNames(), name + " reaches a format with another element order");
        }
    }

    @Test
    void everyFormatRowIsCovered() throws Exception {
        for (String table : List.of("mc-fields.tsv", "mc-members.tsv")) {
            for (String name : rows(table, 4).keySet()) {
                if (name.startsWith("ELEMENT_")) continue;
                assertTrue(SOURCE.containsKey(name) || OLDER.containsKey(name), table + " remaps DefaultVertexFormat." + name + ": add its source order to this test");
            }
        }
    }

    private static VertexFormat resolve(String name, String[] fieldRow, String[] memberRow) throws Exception {
        if (fieldRow != null) {
            String helper = fieldRow[5];
            if (!helper.equals("-") && !helper.equals("none")) {
                int dot = helper.lastIndexOf('.');
                Class<?> c = Class.forName(VertexFormatOrderTest.class.getPackageName() + "." + helper.substring(0, dot));
                return (VertexFormat) c.getMethod(helper.substring(dot + 1)).invoke(null);
            }
            if (!fieldRow[3].equals("-")) name = fieldRow[3];
        } else if (memberRow != null) {
            name = memberRow[3];
        }
        return (VertexFormat) DefaultVertexFormat.class.getField(name).get(null);
    }

    /** Rows of every forward version's table whose owner is DefaultVertexFormat, keyed by the legacy name. */
    private static Map<String, String[]> rows(String table, int columns) throws Exception {
        Map<String, String[]> out = new LinkedHashMap<>();
        List<Path> files = new ArrayList<>();
        try (var dirs = Files.list(FORWARD)) {
            dirs.map(d -> d.resolve(table)).filter(Files::isRegularFile).forEach(files::add);
        }
        for (Path f : files) {
            for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                if (line.startsWith("#")) continue;
                String[] a = line.split("\t");
                if (a.length < columns || !a[0].equals(OWNER)) continue;
                out.put(a[1], a);
            }
        }
        return out;
    }
}
