package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ApiCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyParticleDeserializer;

/** A particle type a 1.15 mod made from its deserializer alone sends its options with their own writer and reads them with that deserializer. */
class LegacyParticle1152Test {
    public record Sized(ParticleType<?> type, int size) implements ParticleOptions {
        @Override
        public ParticleType<?> getType() {
            return type;
        }

        public void writeToNetwork(FriendlyByteBuf buf) {
            buf.writeVarInt(size);
        }
    }

    private static final LegacyParticleDeserializer<Sized> READER = new LegacyParticleDeserializer<>() {
        @Override
        public Sized fromCommand(ParticleType<Sized> type, StringReader reader) throws CommandSyntaxException {
            reader.expect(' ');
            return new Sized(type, reader.readInt());
        }

        @Override
        public Sized fromNetwork(ParticleType<Sized> type, FriendlyByteBuf buf) {
            return new Sized(type, buf.readVarInt());
        }
    };

    @Test
    void theOptionsTravelThroughTheModsReader() {
        ParticleType<?> type = LegacyParticle1152.of(true, READER);
        assertTrue(type.getOverrideLimiter());
        assertSame(READER, ApiCompat.noDeserializer(type));
        assertSame(type.codec(), type.codec());
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            ((LegacyParticle1152) type).streamCodec().encode(buf, new Sized(type, 7));
            assertEquals(new Sized(type, 7), ((LegacyParticle1152) type).streamCodec().decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }
}
