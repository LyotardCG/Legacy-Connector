package org.kylepitcock.legacyconnector.v1_20_1.migrate;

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
}
