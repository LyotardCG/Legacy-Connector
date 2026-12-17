package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** The subtype functions of {@code Codec.dispatch} and {@code partialDispatch}: a 1.20.1 mod answers a {@code Codec}, DFU 8 wants a {@code MapCodec}. */
class DispatchCodecs1201Test {
    record Thing(int size) {}

    private static final Codec<Thing> THING = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("size").forGetter(Thing::size)).apply(i, Thing::new));

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void aDispatchOfOldStyleCodecsDecodes() {
        Function<String, Codec<Thing>> subtype = k -> THING;
        Codec<Thing> codec = Codec.STRING.dispatch("type", t -> "thing", (Function) RoundCompat.mapCodecs(subtype));
        JsonObject json = JsonParser.parseString("{\"type\":\"thing\",\"size\":3}").getAsJsonObject();
        assertEquals(new Thing(3), codec.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void aPartialDispatchOfOldStyleCodecResultsDecodes() {
        // the DFU 4 call shape: the subtype function answers DataResult<Codec>
        Function<String, DataResult<Codec<Thing>>> subtype = k -> "thing".equals(k) ? DataResult.success(THING) : DataResult.error(() -> "unknown " + k);
        Codec<Thing> codec = Codec.STRING.partialDispatch("type", t -> DataResult.success("thing"), (Function) RoundCompat.mapCodecResults(subtype));
        JsonObject json = JsonParser.parseString("{\"type\":\"thing\",\"size\":5}").getAsJsonObject();
        assertEquals(new Thing(5), codec.parse(JsonOps.INSTANCE, json).getOrThrow());
        JsonObject other = JsonParser.parseString("{\"type\":\"other\",\"size\":5}").getAsJsonObject();
        assertEquals(true, codec.parse(JsonOps.INSTANCE, other).isError());
    }
}
