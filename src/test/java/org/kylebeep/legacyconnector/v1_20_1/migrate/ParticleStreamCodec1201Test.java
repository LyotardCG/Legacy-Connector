package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.StringReader;
import com.mojang.serialization.MapCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;

/**
 * A 1.20.1 particle type sent its options with their own {@code writeToNetwork} and read them with the type's deserializer; some mods (AE2's energy
 * particle) answer the old {@code codec()} with null. The stream codec built from that null codec threw on the first particle packet and the server
 * dropped the player ("Failed to encode packet 'clientbound/minecraft:level_particles'").
 */
class ParticleStreamCodec1201Test {
    static final class Options implements ParticleOptions {
        final int power;

        Options(int power) {
            this.power = power;
        }

        @Override
        public ParticleType<?> getType() {
            return TYPE;
        }

        /** The 1.20.1 method the options class still declares (translated mods keep it). */
        public void writeToNetwork(FriendlyByteBuf buf) {
            buf.writeVarInt(power);
            buf.writeUtf("lc");
        }
    }

    static final LegacyParticleDeserializer<Options> DESERIALIZER = new LegacyParticleDeserializer<>() {
        @Override
        public Options fromCommand(ParticleType<Options> type, StringReader reader) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
            reader.expect(' ');
            return new Options(reader.readInt());
        }

        @Override
        public Options fromNetwork(ParticleType<Options> type, FriendlyByteBuf buffer) {
            Options o = new Options(buffer.readVarInt());
            assertEquals("lc", buffer.readUtf());
            return o;
        }
    };

    static final class Type extends ParticleType<Options> {
        Type() {
            super(false);
        }

        @Override
        public MapCodec<Options> codec() {
            return null;
        }

        @Override
        @SuppressWarnings("unchecked")
        public StreamCodec<? super RegistryFriendlyByteBuf, Options> streamCodec() {
            // as the self: bridge answers it for a mod's type whose old codec() is null
            return ApiCompat.legacyParticleStreamCodec(this, null, ApiCompat.noDeserializer(this));
        }
    }

    static final Type TYPE = new Type();

    static {
        ApiCompat.rememberParticleDeserializer(TYPE, DESERIALIZER);
    }

    @Test
    void optionsGoOverTheWireWithTheirOwnWriterAndTheTypesDeserializer() {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            TYPE.streamCodec().encode(buf, new Options(42));
            Options back = TYPE.streamCodec().decode(buf);
            assertEquals(42, back.power);
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test
    void getDeserializerAnswersTheModsOwn() {
        assertSame(DESERIALIZER, ApiCompat.noDeserializer(TYPE));
    }

    static final com.mojang.serialization.Codec<ParticleOptions> MAP = ApiCompat.legacyParticleMapCodec(TYPE, DESERIALIZER, () -> RegistryAccess.EMPTY).codec();

    @Test
    void savedOptionsReadBackThroughTheModsOwnWriterAndReader() {
        net.minecraft.nbt.Tag tag = MAP.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, new Options(42)).getOrThrow();
        assertEquals(net.minecraft.nbt.Tag.TAG_BYTE_ARRAY, ((net.minecraft.nbt.CompoundTag) tag).get("data").getId());
        Options back = (Options) MAP.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(42, back.power);
    }

    @Test
    void theOldCommandTextIsReadByTheDeserializer() {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("command", "7");
        assertEquals(7, ((Options) MAP.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag).getOrThrow()).power);
        tag.putString("command", "x");
        assertTrue(MAP.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag).error().isPresent());
    }
}
