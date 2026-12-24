package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import net.minecraft.world.level.storage.loot.LootPool;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.CritCompat;

/**
 * 1.16's {@code LootPool.Serializer}, the gson adapter of a loot pool (mods registered it, or a subclass of it, with a gson of their own to read pools of
 * their data). 1.20.5 reads pools through {@code LootPool.CODEC}; this adapter reads and writes the same JSON through it.
 */
public class LootPoolSerializer1165 implements JsonDeserializer<LootPool>, JsonSerializer<LootPool> {
    @Override
    public LootPool deserialize(JsonElement json, Type type, JsonDeserializationContext context) {
        LootPool pool = CritCompat.decode(LootPool.CODEC, json);
        if (pool == null) throw new com.google.gson.JsonParseException("Invalid loot pool " + json);
        return pool;
    }

    @Override
    public JsonElement serialize(LootPool pool, Type type, JsonSerializationContext context) {
        return CritCompat.encode(LootPool.CODEC, pool);
    }
}
