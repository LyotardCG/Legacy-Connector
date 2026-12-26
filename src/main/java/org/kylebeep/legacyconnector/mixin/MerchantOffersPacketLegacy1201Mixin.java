package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.world.item.trading.MerchantOffers;
import org.kylebeep.legacyconnector.v1_20_1.migrate.PacketCompat1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1's merchant offers packet wrote its list with {@code offers.writeToStream(buf)} and read it with {@code MerchantOffers.createFromStream(buf)};
 * 1.21.1 uses the list's stream codec. The packet goes through the put-back methods ({@code LegacyMerchantOffersMethodsMixin}), so a 1.20.1 mod's
 * injections into them (extra per-offer data after the list) write and read at the same place in the packet. Without such an injection the bytes are
 * the stream codec's own.
 */
@Mixin(ClientboundMerchantOffersPacket.class)
public abstract class MerchantOffersPacketLegacy1201Mixin {
    @WrapOperation(method = "write", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/codec/StreamCodec;encode(Ljava/lang/Object;Ljava/lang/Object;)V"))
    private void legacyconnector$writeOffers(StreamCodec<?, ?> codec, Object buf, Object offers, Operation<Void> original) {
        if (codec == MerchantOffers.STREAM_CODEC) PacketCompat1201.writeOffers((MerchantOffers) offers, (RegistryFriendlyByteBuf) buf);
        else original.call(codec, buf, offers);
    }

    @WrapOperation(method = "<init>(Lnet/minecraft/network/RegistryFriendlyByteBuf;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/codec/StreamCodec;decode(Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object legacyconnector$readOffers(StreamCodec<?, ?> codec, Object buf, Operation<Object> original) {
        return codec == MerchantOffers.STREAM_CODEC ? PacketCompat1201.readOffers((RegistryFriendlyByteBuf) buf) : original.call(codec, buf);
    }
}
