package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSerializationContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A wrapped loot codec runs the handlers of a dropped 1.20.1 loot Serializer mixin: they read and write their own JSON field. */
class LootSerializerHooks1201Test {
    /** A loot object a mod's mixin gave an extra field. */
    static final class Fn {
        final int count;
        String extra;

        Fn(int count) {
            this.count = count;
        }
    }

    static final MapCodec<Fn> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.INT.fieldOf("count").forGetter(f -> f.count)).apply(i, Fn::new));

    /** The handlers as a 1.20.1 mixin wrote them (the mixin class, dropped from its config, is a plain class). */
    public static final class Handlers {
        public void save(JsonObject json, Fn fn, JsonSerializationContext context, CallbackInfo ci) {
            if (fn.extra != null) json.addProperty("custom_extra", fn.extra);
        }

        public Fn read(Fn fn, JsonObject json, JsonDeserializationContext context, Object[] conditions) {
            if (json.has("custom_extra")) fn.extra = json.get("custom_extra").getAsString();
            return fn;
        }

        public void readCir(JsonObject json, JsonDeserializationContext context, CallbackInfoReturnable<Fn> cir) {
            if (json.has("replace")) cir.setReturnValue(new Fn(99));
        }

        public Fn broken(Fn fn, JsonObject json) {
            throw new IllegalStateException("broken handler");
        }
    }

    private static LootSerializerHooks1201.Hook hook(String name, boolean save) throws Exception {
        for (var m : Handlers.class.getMethods()) {
            if (m.getName().equals(name)) return new LootSerializerHooks1201.Hook(Fn.class, save, m, new Handlers());
        }
        throw new AssertionError(name);
    }

    @AfterEach
    void reset() {
        LootSerializerHooks1201.use(null);
    }

    @Test
    void theHandlersReadAndWriteTheirField() throws Exception {
        LootSerializerHooks1201.use(List.of(hook("save", true), hook("read", false)));
        MapCodec<Fn> codec = LootSerializerHooks1201.wrap(CODEC);
        Fn fn = codec.codec().parse(JsonOps.INSTANCE, JsonParser.parseString("{\"count\":3,\"custom_extra\":\"marker\"}")).getOrThrow();
        assertEquals(3, fn.count);
        assertEquals("marker", fn.extra);
        JsonElement written = codec.codec().encodeStart(JsonOps.INSTANCE, fn).getOrThrow();
        assertEquals(JsonParser.parseString("{\"count\":3,\"custom_extra\":\"marker\"}"), written);
    }

    @Test
    void aCallbackHandlerMayReplaceTheObject() throws Exception {
        LootSerializerHooks1201.use(List.of(hook("readCir", false)));
        Fn fn = LootSerializerHooks1201.wrap(CODEC).codec().parse(JsonOps.INSTANCE, JsonParser.parseString("{\"count\":3,\"replace\":true}")).getOrThrow();
        assertEquals(99, fn.count);
    }

    @Test
    void aFailingHandlerLeavesTheObjectAsTheCodecReadIt() throws Exception {
        LootSerializerHooks1201.use(List.of(hook("broken", false)));
        Fn fn = LootSerializerHooks1201.wrap(CODEC).codec().parse(JsonOps.INSTANCE, JsonParser.parseString("{\"count\":5}")).getOrThrow();
        assertEquals(5, fn.count);
        assertNull(fn.extra);
    }

    @Test
    void withoutHandlersTheCodecWritesOnlyItsOwnFields() {
        LootSerializerHooks1201.use(List.of());
        Fn fn = new Fn(1);
        fn.extra = "x";
        JsonElement written = LootSerializerHooks1201.wrap(CODEC).codec().encodeStart(JsonOps.INSTANCE, fn).getOrThrow();
        assertFalse(written.getAsJsonObject().has("custom_extra"));
    }
}
