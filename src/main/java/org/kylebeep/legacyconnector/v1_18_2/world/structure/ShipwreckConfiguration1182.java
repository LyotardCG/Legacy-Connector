package org.kylebeep.legacyconnector.v1_18_2.world.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** {@code ShipwreckConfiguration} of 1.14 to 1.18.2: a beached ship or a sunken one (since 1.19 two structures, {@code shipwreck_beached} and {@code shipwreck}). */
public class ShipwreckConfiguration1182 implements FeatureConfiguration {
    public static final Codec<ShipwreckConfiguration1182> CODEC =
            Codec.BOOL.fieldOf("is_beached").orElse(false).xmap(ShipwreckConfiguration1182::new, c -> c.isBeached).codec();

    public final boolean isBeached;

    public ShipwreckConfiguration1182(boolean isBeached) {
        this.isBeached = isBeached;
    }

    /** 1.14 and 1.15's deserializer. */
    public static ShipwreckConfiguration1182 deserialize(Dynamic<?> dynamic) {
        return CODEC.parse(dynamic).getOrThrow(IllegalArgumentException::new);
    }
}
