package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** 1.20.1 MappedRegistry internals in their 1.21.1 shape, and DFU 6's lenient optional field. */
class RegistryInternals1201Test {

    @Test
    void theToIdViewReadsAndEditsTheRegistrysOwnMap() {
        Reference2IntOpenHashMap<String> real = new Reference2IntOpenHashMap<>();
        real.defaultReturnValue(-1);
        String a = new String("a"), b = new String("b");
        real.put(a, 0);
        real.put(b, 1);
        Object2IntMap<String> view = new RegistryInternals1201.View<>(real);
        assertEquals(1, view.getInt(b));
        assertEquals(-1, view.getInt(new String("b")), "identity keys, as both versions' maps");
        assertEquals(1, view.removeInt(b));
        assertFalse(real.containsKey(b));
        view.put(b, 5);
        assertEquals(5, real.getInt(b));
        view.object2IntEntrySet().iterator().next().setValue(9);
        assertTrue(real.containsValue(9));
        assertEquals(2, view.size());
    }

    @Test
    void theCacheOf1201ReadsAsNotBuilt() {
        assertEquals(null, RegistryInternals1201.holdersInOrder(null));
    }

    @Test
    void anOptionalFieldThatFailsToParseReadsAsAbsentAsInDfu6() {
        var codec = MiscCompat.optionalField("n", Codec.INT).codec();
        JsonObject bad = new JsonObject();
        bad.add("n", new JsonPrimitive("not a number"));
        assertEquals(Optional.of(Optional.empty()), codec.parse(JsonOps.INSTANCE, bad).result());
        JsonObject good = new JsonObject();
        good.add("n", new JsonPrimitive(3));
        assertEquals(Optional.of(Optional.of(3)), codec.parse(JsonOps.INSTANCE, good).result());
    }
}
