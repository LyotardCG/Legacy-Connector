package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A mesh-definition variant's own model overrides (a knife's backstab pose, a bow's pull stages) are flattened into the wrapper model with
 * the variant's mesh predicate added, after the variant's base entry: the game resolves the overrides of one model only once.
 */
class MeshOverrides1122Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static void put(Map<String, Supplier<byte[]>> out, String file, String json) {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        out.put(file, () -> bytes);
    }

    private static JsonObject mesh(int index) {
        JsonObject p = new JsonObject();
        p.addProperty(Assets1122.MESH_PROPERTY.toString(), index);
        return p;
    }

    @Test
    void aVariantsOwnOverridesFollowItsBaseEntryWithTheMeshPredicateAdded() {
        Map<String, Supplier<byte[]>> out = new HashMap<>();
        put(out, "assets/meshtest/models/item/blade.json",
                "{\"parent\":\"item/handheld\",\"overrides\":[{\"predicate\":{\"backstab\":1},\"model\":\"meshtest:item/blade_stab\"}]}");
        put(out, "assets/meshtest/models/item/bow.json", "{\"parent\":\"item/generated\",\"overrides\":["
                + "{\"predicate\":{\"loaded\":1,\"charge\":0},\"model\":\"meshtest:item/bow_1\"},"
                + "{\"predicate\":{\"loaded\":1,\"charge\":0.5},\"model\":\"meshtest:item/bow_2\"}]}");
        put(out, "assets/meshtest/models/item/bow_2.json",
                "{\"parent\":\"item/generated\",\"overrides\":[{\"predicate\":{\"lit\":1},\"model\":\"meshtest:item/bow_2_lit\"}]}");

        JsonArray overrides = new JsonArray();
        Assets1122.addMeshOverride(overrides, mesh(1), "meshtest:item/blade", out, 0);
        Assets1122.addMeshOverride(overrides, mesh(2), "meshtest:item/bow", out, 0);

        String mesh = Assets1122.MESH_PROPERTY.toString();
        JsonArray expected = JsonParser.parseString("["
                + "{\"predicate\":{\"" + mesh + "\":1},\"model\":\"meshtest:item/blade\"},"
                + "{\"predicate\":{\"" + mesh + "\":1,\"backstab\":1},\"model\":\"meshtest:item/blade_stab\"},"
                + "{\"predicate\":{\"" + mesh + "\":2},\"model\":\"meshtest:item/bow\"},"
                + "{\"predicate\":{\"" + mesh + "\":2,\"loaded\":1,\"charge\":0},\"model\":\"meshtest:item/bow_1\"},"
                + "{\"predicate\":{\"" + mesh + "\":2,\"loaded\":1,\"charge\":0.5},\"model\":\"meshtest:item/bow_2\"},"
                + "{\"predicate\":{\"" + mesh + "\":2,\"loaded\":1,\"charge\":0.5,\"lit\":1},\"model\":\"meshtest:item/bow_2_lit\"}"
                + "]").getAsJsonArray();
        assertEquals(expected, overrides);
    }

    @Test
    void aVariantWithoutOverridesGetsItsBaseEntryOnly() {
        Map<String, Supplier<byte[]>> out = new HashMap<>();
        put(out, "assets/meshtest/models/item/plain.json", "{\"parent\":\"item/generated\"}");
        JsonArray overrides = new JsonArray();
        Assets1122.addMeshOverride(overrides, mesh(3), "meshtest:item/plain", out, 0);
        assertEquals(1, overrides.size());
        assertEquals("meshtest:item/plain", overrides.get(0).getAsJsonObject().get("model").getAsString());
    }

    @Test
    void anotherItemsMeshWrapperIsNotFlattened() {
        // a block group's items share one mesh definition: each variant names another item's model, itself a mesh wrapper
        String mesh = Assets1122.MESH_PROPERTY.toString();
        Map<String, Supplier<byte[]>> out = new HashMap<>();
        put(out, "assets/meshtest/models/item/ore_a.json", "{\"parent\":\"meshtest:item/base_a\",\"overrides\":["
                + "{\"predicate\":{\"" + mesh + "\":1},\"model\":\"meshtest:item/ore_a\"},"
                + "{\"predicate\":{\"" + mesh + "\":2},\"model\":\"meshtest:item/ore_b\"}]}");
        put(out, "assets/meshtest/models/item/ore_b.json", "{\"parent\":\"meshtest:item/base_b\",\"overrides\":["
                + "{\"predicate\":{\"" + mesh + "\":1},\"model\":\"meshtest:item/ore_a\"},"
                + "{\"predicate\":{\"" + mesh + "\":2},\"model\":\"meshtest:item/ore_b\"}]}");
        JsonArray overrides = new JsonArray();
        Assets1122.addMeshOverride(overrides, mesh(1), "meshtest:item/ore_a", out, 0);
        Assets1122.addMeshOverride(overrides, mesh(2), "meshtest:item/ore_b", out, 0);
        assertEquals(2, overrides.size(), "one entry per variant, no nesting of the other wrappers");
    }
}
