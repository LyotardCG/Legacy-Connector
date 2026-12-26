package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.CompressionDecoder;
import org.kylebeep.legacyconnector.core.PacketLimits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Reads packets up to {@link PacketLimits#MAX_UNCOMPRESSED} bytes before compression instead of vanilla's 8 MiB: a pack's recipe sync
 * packet with legacy content went past it ("Badly compressed packet"). The sender needs {@link CompressionEncoderLimitMixin}.
 */
@Mixin(CompressionDecoder.class)
public abstract class CompressionDecoderLimitMixin {
    @ModifyExpressionValue(method = "decode(Lio/netty/channel/ChannelHandlerContext;Lio/netty/buffer/ByteBuf;Ljava/util/List;)V",
            at = @At(value = "CONSTANT", args = "intValue=" + PacketLimits.VANILLA_MAX_UNCOMPRESSED), require = 0)
    private int legacyconnector$maxUncompressed(int max) {
        return Math.max(max, PacketLimits.MAX_UNCOMPRESSED);
    }
}
