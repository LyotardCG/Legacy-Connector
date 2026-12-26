package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.trading.MerchantOffers;

/** 1.20.1 packet accessors that answer with holders now, and stream methods that became stream codecs. */
public final class PacketCompat1201 {
    private PacketCompat1201() {
    }

    /** {@code ServerboundSetCreativeModeSlotPacket.slotNum} was an int. */
    public static int creativeSlot(net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket packet) {
        return packet.slotNum();
    }

    /** {@code ClientboundUpdateMobEffectPacket.getEffect()} returned the effect itself. */
    public static MobEffect effectOf(ClientboundUpdateMobEffectPacket packet) {
        return packet.getEffect().value();
    }

    /** {@code ClientboundRemoveMobEffectPacket.getEffect()}: the packet is a record whose component is a holder now. */
    public static MobEffect effectOf(ClientboundRemoveMobEffectPacket packet) {
        return packet.effect().value();
    }

    /** {@code MerchantOffers.writeToStream(buf)}: through the put-back method (legacy injections into it append), as the merchant offers packet writes it. */
    public static void writeOffers(MerchantOffers offers, FriendlyByteBuf buf) {
        if ((Object) offers instanceof LegacyNbtHooks1201.Streamed s) s.writeToStream(buf);
        else encodeOffers(offers, buf);
    }

    /** {@code MerchantOffers.createFromStream(buf)}: through the put-back static method (legacy injections into it read what theirs appended). */
    public static MerchantOffers readOffers(FriendlyByteBuf buf) {
        java.lang.invoke.MethodHandle read = CREATE_FROM_STREAM.get();
        if (read == null) return decodeOffers(buf);
        try {
            return (MerchantOffers) read.invokeExact(buf);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    /** The list as 1.21.1 writes it: the put-back {@code writeToStream} itself. */
    public static void encodeOffers(MerchantOffers offers, FriendlyByteBuf buf) {
        MerchantOffers.STREAM_CODEC.encode(registryView(buf), offers);
    }

    /** The list as 1.21.1 reads it: the put-back {@code createFromStream} itself. */
    public static MerchantOffers decodeOffers(FriendlyByteBuf buf) {
        return MerchantOffers.STREAM_CODEC.decode(registryView(buf));
    }

    /** The put-back {@code MerchantOffers.createFromStream} (private static: Mixin adds no other static), null without the layer's mixin. */
    private static final java.util.function.Supplier<java.lang.invoke.MethodHandle> CREATE_FROM_STREAM = com.google.common.base.Suppliers.memoize(() -> {
        try {
            java.lang.reflect.Method m = MerchantOffers.class.getDeclaredMethod("createFromStream", FriendlyByteBuf.class);
            m.setAccessible(true);
            return java.lang.invoke.MethodHandles.lookup().unreflect(m);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    })::get;

    /** {@code ParticleArgument.readParticle(reader, particleTypeLookup)}: 1.21.1 takes the whole registry provider. */
    public static ParticleOptions readParticle(StringReader reader, HolderLookup<?> particleTypes) throws CommandSyntaxException {
        return ParticleArgument.readParticle(reader, MigrateContext.provider());
    }

    /** The same bytes and indices as {@code buf}, with the registries the codecs need. */
    private static RegistryFriendlyByteBuf registryView(FriendlyByteBuf buf) {
        return buf instanceof RegistryFriendlyByteBuf r ? r : new RegistryFriendlyByteBuf(buf, MigrateContext.registries());
    }

    /** 1.18.2's {@code ClientboundUpdateMobEffectPacket.getEffectId()}: the effect's number. */
    public static int effectId(ClientboundUpdateMobEffectPacket packet) {
        return MiddleCompat.effectGetId(packet.getEffect().value());
    }

    /** {@code ClientboundUpdateMobEffectPacket.getEffectAmplifier()} up to 1.20.1: a byte. */
    public static byte effectAmplifier(ClientboundUpdateMobEffectPacket packet) {
        return (byte) (packet.getEffectAmplifier() & 255);
    }

    /**
     * {@code ClientboundUpdateMobEffectPacket.isSuperLongDuration()} up to 1.19.2, which sent at most 32767 ticks and called that value super long; 1.21.1
     * sends the duration itself, and -1 for an infinite one.
     */
    public static boolean superLongDuration(ClientboundUpdateMobEffectPacket packet) {
        return packet.getEffectDurationTicks() >= 32767 || packet.getEffectDurationTicks() == net.minecraft.world.effect.MobEffectInstance.INFINITE_DURATION;
    }
}
