package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/**
 * A mod's Gson with an NBT adapter registered for exactly {@code CompoundTag}: a layer tag view (a subclass) reaches that adapter as a plain tag, as the
 * 1.20.1 stack tag did; without that Gson took its reflective adapter for the subclass.
 */
class GsonTags1201Test {
    /** A layer tag view stand-in: a CompoundTag subclass in the layer's package, as the stack tag view is. */
    static final class View extends CompoundTag {
        final Object owner = new Object();
    }

    @Test
    void aLayerTagViewReachesTheModsTagAdapter() {
        Gson gson = new GsonBuilder().registerTypeAdapter(CompoundTag.class, (JsonSerializer<CompoundTag>) (t, type, ctx) -> new JsonPrimitive(t.toString())).create();
        View view = new View();
        view.putInt("Damage", 3);
        JsonElement out = GsonTags1201.toJsonTree(gson, view);
        assertEquals(new JsonPrimitive("{Damage:3}"), out);
        Object other = "text";
        assertSame(other, GsonTags1201.plain(other));
        CompoundTag plain = new CompoundTag();
        assertSame(plain, GsonTags1201.plain(plain));
    }
}
