package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.serialization.Codec;

/**
 * A mod's own 1.20.1 {@code ParticleType} subclass: it implements the old {@code codec()} (a plain codec, null in some mods that only send their particles
 * over the network). The class implements this interface ({@code self:} row of mc-bridges.tsv) and its 1.21.1 {@code streamCodec()} is answered by
 * {@link ApiCompat#particleStreamCodecOf}, which reads the codec through it.
 */
public interface LegacyParticleType {
    Codec<?> codec();
}
