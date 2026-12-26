package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ApiCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyParticleDeserializer;

/**
 * {@code new ParticleType<>(alwaysShow, deserializer)}: up to 1.15.2 the class was not abstract and its deserializer was all it needed; 1.16 made
 * {@code codec()} abstract. Commands, saved data and packets go through the mod's deserializer and its options' own writer.
 */
public final class LegacyParticle1152 extends ParticleType<ParticleOptions> {
    private final MapCodec<ParticleOptions> codec;
    private final StreamCodec<? super RegistryFriendlyByteBuf, ParticleOptions> streamCodec;

    @SuppressWarnings("unchecked")
    private LegacyParticle1152(boolean alwaysShow, LegacyParticleDeserializer<?> deserializer) {
        super(alwaysShow);
        ApiCompat.rememberParticleDeserializer(this, deserializer);
        codec = ApiCompat.particleMapCodec(this, deserializer);
        streamCodec = ApiCompat.particleStreamCodec(this, deserializer);
    }

    public static ParticleType<?> of(boolean alwaysShow, LegacyParticleDeserializer<?> deserializer) {
        return new LegacyParticle1152(alwaysShow, deserializer);
    }

    @Override
    public MapCodec<ParticleOptions> codec() {
        return codec;
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, ParticleOptions> streamCodec() {
        return streamCodec;
    }
}
