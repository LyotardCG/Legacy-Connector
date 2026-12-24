package org.kylepitcock.legacyconnector.v1_18_2.world;

import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MiddleCompat;
import org.junit.jupiter.api.Test;

/** The bridged codec() wraps the very map codec the mod's registration was given (the registry finds the type by it). */
class KeyDispatch1182Test {
    @Test
    void aUnitCodecKeepsItsMapCodec() {
        Codec<String> unit = Codec.unit("rule");
        MapCodec<String> registered = MiddleCompat.asMapCodec(unit);
        assertSame(registered, KeyDispatch1182.of(unit).codec());
    }

    @Test
    void anotherCodecGetsOneMapCodecForRegistrationAndBridge() {
        Codec<Integer> plain = Codec.INT;
        MapCodec<Integer> registered = MiddleCompat.asMapCodec(plain);
        assertSame(registered, KeyDispatch1182.of(plain).codec());
    }
}
