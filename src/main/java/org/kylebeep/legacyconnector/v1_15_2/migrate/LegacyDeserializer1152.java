package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.Dynamic;
import net.minecraft.core.Registry;

/** Stand-in for {@code net.minecraft.util.Deserializer} of 1.14 and 1.15: something read from a {@code Dynamic}. */
public interface LegacyDeserializer1152<T> {
    T deserialize(Dynamic<?> data);

    static Object deserialize(Dynamic<?> data, Registry<?> registry, String key, Object fallback) {
        return Deserialized1152.deserialize(data, registry, key, fallback);
    }
}
