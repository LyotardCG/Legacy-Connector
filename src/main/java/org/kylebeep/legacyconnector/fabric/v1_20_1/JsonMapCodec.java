package org.kylebeep.legacyconnector.fabric.v1_20_1;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.function.Function;
import java.util.stream.Stream;

/** Reads and writes a whole object as the {@link JsonObject} the 1.20.1 method of a mod takes or fills. */
final class JsonMapCodec<T> extends MapCodec<T> {
    private final Function<JsonObject, T> read;
    private final Function<T, JsonObject> write;

    JsonMapCodec(Function<JsonObject, T> read, Function<T, JsonObject> write) {
        this.read = read;
        this.write = write;
    }

    @Override
    public <O> Stream<O> keys(DynamicOps<O> ops) {
        return Stream.empty();
    }

    @Override
    public <O> DataResult<T> decode(DynamicOps<O> ops, MapLike<O> input) {
        try {
            JsonObject json = new JsonObject();
            input.entries().forEach(e -> json.add(ops.getStringValue(e.getFirst()).getOrThrow(), ops.convertTo(JsonOps.INSTANCE, e.getSecond())));
            return DataResult.success(read.apply(json));
        } catch (RuntimeException e) {
            return DataResult.error(() -> String.valueOf(e.getMessage()));
        }
    }

    @Override
    public <O> RecordBuilder<O> encode(T value, DynamicOps<O> ops, RecordBuilder<O> out) {
        try {
            for (var e : write.apply(value).entrySet()) {
                JsonElement v = e.getValue();
                out.add(e.getKey(), JsonOps.INSTANCE.convertTo(ops, v));
            }
            return out;
        } catch (RuntimeException e) {
            return out.withErrorsFrom(DataResult.error(() -> String.valueOf(e.getMessage())));
        }
    }
}
