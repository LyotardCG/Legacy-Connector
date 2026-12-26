package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RefmapsTest {
    private static final String REFMAP = "{\"mappings\":{\"a/b/OptionsMixin\":{\"loadOptions()V\":\"Lnet/minecraft/client/Options;load()V\"}},"
            + "\"data\":{}}";

    private static Map<String, byte[]> jar(String refmapName, boolean configNamesIt) {
        Map<String, byte[]> r = new HashMap<>();
        r.put(refmapName, REFMAP.getBytes(StandardCharsets.UTF_8));
        String config = "{\"package\":\"a.b\",\"mixins\":[\"OptionsMixin\"]" + (configNamesIt ? ",\"refmap\":\"" + refmapName + "\"" : "") + "}";
        r.put("mixins.example.json", config.getBytes(StandardCharsets.UTF_8));
        // a data file that happens to have a "mappings" object is no refmap
        r.put("data/example/other.json", "{\"mappings\":{\"x\":{\"y\":\"z\"}}}".getBytes(StandardCharsets.UTF_8));
        return r;
    }

    @Test
    void aRefmapTheConfigNamesIsReadWhateverItsName() {
        Map<String, Map<String, String>> names = Refmaps.parseNames(jar("refmap.example.json", true));
        assertEquals("Lnet/minecraft/client/Options;load()V", names.get("a/b/OptionsMixin").get("loadOptions()V"));
        assertEquals("()V", Refmaps.parse(jar("refmap.example.json", true)).get("a/b/OptionsMixin").get("loadOptions()V"));
        assertTrue(!names.containsKey("x"), "a JSON file no config names and not called *refmap.json is not read");
    }

    @Test
    void theUsualFileNameNeedsNoConfig() {
        assertEquals("Lnet/minecraft/client/Options;load()V",
                Refmaps.parseNames(jar("example.refmap.json", false)).get("a/b/OptionsMixin").get("loadOptions()V"));
        assertTrue(Refmaps.parseNames(jar("refmap.example.json", false)).isEmpty());
    }

    /** A multi-loader mod's Forge jar with its Fabric build's refmap beside its own: the config's file counts, whichever comes first in the jar. */
    @Test
    void theFabricRefmapOfAMultiLoaderJarSaysNothing() {
        String fabric = "{\"mappings\":{\"a/b/ChestMixin\":{\"save\":\"Lnet/minecraft/class_2627;method_11007(Lnet/minecraft/class_2487;)V\",\"x\":\"Lnet/minecraft/class_1;method_1()V\"}}}";
        String forge = "{\"mappings\":{\"a/b/ChestMixin\":{\"save\":\"Lnet/minecraft/C;m_1_(Lnet/minecraft/nbt/CompoundTag;)V\"}}}";
        for (boolean fabricFirst : new boolean[] {true, false}) {
            Map<String, byte[]> r = new java.util.LinkedHashMap<>();
            if (fabricFirst) r.put("mod-refmap.json", fabric.getBytes(StandardCharsets.UTF_8));
            r.put("mod.refmap.json", forge.getBytes(StandardCharsets.UTF_8));
            r.put("mod-refmap.json", fabric.getBytes(StandardCharsets.UTF_8));
            r.put("mod.mixins.json", "{\"package\":\"a.b\",\"refmap\":\"mod.refmap.json\"}".getBytes(StandardCharsets.UTF_8));
            assertEquals(Map.of("save", "(Lnet/minecraft/nbt/CompoundTag;)V"), Refmaps.parse(r).get("a/b/ChestMixin"));
            assertEquals(Map.of("save", "Lnet/minecraft/C;m_1_(Lnet/minecraft/nbt/CompoundTag;)V"), Refmaps.parseNames(r).get("a/b/ChestMixin"));
        }
    }
}
