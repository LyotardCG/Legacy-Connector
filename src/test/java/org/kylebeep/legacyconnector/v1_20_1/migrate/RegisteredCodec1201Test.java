package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import org.junit.jupiter.api.Test;

/** The value of a 1.20.1 registry of codecs, which holds map codecs in 1.21.1, read as the codec it was. */
class RegisteredCodec1201Test {
    private static final MapCodec<String> REGISTERED = Codec.STRING.fieldOf("biome");

    @Test
    @SuppressWarnings("unchecked")
    void aMapCodecReadsAsItsCodecAndLeadsBackToTheRegisteredOne() {
        Codec<String> codec = (Codec<String>) EntityCompat.asCodec(REGISTERED);
        assertEquals(JsonParser.parseString("{\"biome\":\"minecraft:plains\"}"), codec.encodeStart(JsonOps.INSTANCE, "minecraft:plains").getOrThrow());
        assertSame(codec, EntityCompat.asCodec(REGISTERED));
        assertSame(REGISTERED, EntityCompat.toMapCodec(codec), "a registry finds the type by its map codec");
    }

    @Test
    void anythingElseIsCastAsBefore() {
        assertSame(Codec.STRING, EntityCompat.asCodec(Codec.STRING));
        assertThrows(ClassCastException.class, () -> EntityCompat.asCodec("no codec"));
    }
}
