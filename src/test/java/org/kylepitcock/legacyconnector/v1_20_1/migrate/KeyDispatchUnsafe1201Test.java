package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

/** DFU 6's {@code KeyDispatchCodec.unsafe} as {@link RoundCompat#keyDispatchUnsafe} builds it on DFU 8: plain and map-backed subtype codecs. */
class KeyDispatchUnsafe1201Test {

    @SuppressWarnings("unchecked")
    private static Codec<Integer> dispatch(Codec<Integer> subtype) {
        return RoundCompat.keyDispatchUnsafe("type", Codec.STRING,
                (java.util.function.Function<Integer, DataResult<String>>) v -> DataResult.success("num"),
                (java.util.function.Function<String, DataResult<Codec<Integer>>>) k ->
                        "num".equals(k) ? DataResult.success(subtype) : DataResult.error(() -> "unknown " + k),
                (java.util.function.Function<Integer, DataResult<Codec<Integer>>>) v -> DataResult.success(subtype)).codec();
    }

    private static void roundTrips(Codec<Integer> subtype) {
        Codec<Integer> codec = dispatch(subtype);
        JsonObject json = codec.encodeStart(JsonOps.INSTANCE, 7).getOrThrow().getAsJsonObject();
        assertEquals("num", json.get("type").getAsString());
        assertEquals(7, json.get("n").getAsInt(), "the subtype's fields sit beside the key, not under \"value\"");
        assertEquals(7, codec.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void mapBackedSubtypeCodec() {
        roundTrips(Codec.INT.fieldOf("n").codec());
    }

    @Test
    void plainSubtypeCodecReadsTheWholeMap() {
        roundTrips(Codec.INT.fieldOf("n").codec().xmap(i -> i, i -> i));
    }

    @Test
    void unknownKeyIsAnError() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "other");
        assertTrue(dispatch(Codec.INT.fieldOf("n").codec()).parse(JsonOps.INSTANCE, json).error().isPresent());
    }
}
