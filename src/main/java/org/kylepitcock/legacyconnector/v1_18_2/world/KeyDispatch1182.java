package org.kylepitcock.legacyconnector.v1_18_2.world;

import com.mojang.serialization.Codec;
import net.minecraft.util.KeyDispatchDataCodec;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.EntityCompat;

/**
 * 1.18.2's {@code codec()} of a surface rule, surface condition or density function answered a {@code Codec}; 1.19 made it a
 * {@code KeyDispatchDataCodec}, which 1.21.1 calls to write the value as data (the registry finds the type by its map codec). A mod's own
 * implementation (Blue Skies' rules) had no 1.21.1 method, so its noise settings could not be written and its dimension fell back to the overworld
 * generator. The bridge wraps the mod's codec around the same map codec its registration was given ({@link EntityCompat#toMapCodec}).
 */
public final class KeyDispatch1182 {
    private KeyDispatch1182() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static KeyDispatchDataCodec of(Codec codec) {
        return codec == null ? null : KeyDispatchDataCodec.of((com.mojang.serialization.MapCodec) EntityCompat.toMapCodec(codec));
    }
}
