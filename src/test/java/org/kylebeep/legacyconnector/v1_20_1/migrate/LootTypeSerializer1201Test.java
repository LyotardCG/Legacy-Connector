package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.20.1's {@code SerializerType.getSerializer()}: a mod writing a nested loot object by hand calls
 * {@code provider.getType().getSerializer().serialize(json, provider, context)} (Iron's Spells' spell randomizer writes its quality range so). The serializer
 * over 1.21.1's map codec writes the codec's fields into the given object, without the type key (1.20.1 left that to the caller), and reads them back.
 */
class LootTypeSerializer1201Test {
    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @SuppressWarnings("unchecked")
    @Test
    void aNumberProviderIsWrittenAndReadThroughItsTypesCodec() {
        NumberProvider range = UniformGenerator.between(2.0F, 5.0F);
        LegacyLootSerializer<Object> serializer = LootCompat.typeSerializer(range.getType());

        JsonObject json = new JsonObject();
        json.addProperty("kept", 1);   // the caller's own fields stay: serialize adds to the object it is given
        serializer.serialize(json, range, null);

        assertEquals(1, json.get("kept").getAsInt());
        assertFalse(json.has("type"), "the type key is the caller's, as in 1.20.1");
        assertTrue(json.has("min") && json.has("max"), json.toString());

        Object back = serializer.deserialize(json, null);
        UniformGenerator read = assertInstanceOf(UniformGenerator.class, back);
        assertEquals(2.0F, assertInstanceOf(ConstantValue.class, read.min()).value());
        assertEquals(5.0F, assertInstanceOf(ConstantValue.class, read.max()).value());
    }

    /** 1.14 to 1.16: a mod's function asks its context for a {@code RandomValueBounds}, and its JSON gives a plain number. */
    @Test
    void aNumberIsARangeWhereTheSerializerAsksForOne() {
        Object[] read = new Object[2];
        LootCompat.codec(new LegacyLootSerializer<Object>() {
            @Override
            public void serialize(JsonObject json, Object value, com.google.gson.JsonSerializationContext context) {}

            @Override
            public Object deserialize(JsonObject json, com.google.gson.JsonDeserializationContext context) {
                read[0] = net.minecraft.util.GsonHelper.getAsObject(json, "power", context, UniformGenerator.class);
                read[1] = net.minecraft.util.GsonHelper.getAsObject(json, "count", context, UniformGenerator.class);
                return json;
            }
        }).codec().parse(com.mojang.serialization.JsonOps.INSTANCE, com.google.gson.JsonParser.parseString("{\"power\": 3, \"count\": {\"min\": 1, \"max\": 4}}")).getOrThrow();
        assertEquals(UniformGenerator.between(3.0F, 3.0F), read[0]);
        assertEquals(UniformGenerator.between(1.0F, 4.0F), read[1]);
    }

    /** 1.17 to 1.20.1: the bounds of a range may be providers themselves; the range adapter of 1.16 must not flatten them to numbers. */
    @Test
    void aRangeOfProvidersKeepsThemWhenItIsWritten() {
        var adapter = new org.kylebeep.legacyconnector.v1_16_5.migrate.RandomValueBoundsSerializer1165();
        UniformGenerator nested = new UniformGenerator(UniformGenerator.between(1.0F, 2.0F), ConstantValue.exactly(9.0F));
        assertEquals(nested, adapter.deserialize(adapter.serialize(nested, UniformGenerator.class, null), UniformGenerator.class, null));
        UniformGenerator plain = UniformGenerator.between(1.0F, 4.0F);
        assertEquals("{\"min\":1.0,\"max\":4.0}", adapter.serialize(plain, UniformGenerator.class, null).toString());
        assertEquals(plain, adapter.deserialize(adapter.serialize(plain, UniformGenerator.class, null), UniformGenerator.class, null));
    }
}
