package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.CompressionEncoder;
import org.kylebeep.legacyconnector.core.PacketLimits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sends packets up to {@link PacketLimits#MAX_UNCOMPRESSED} bytes before compression instead of refusing anything over vanilla's 8 MiB
 * ("Attempted to send packet over maximum protocol size"). The receiver needs {@link CompressionDecoderLimitMixin}; this mod applies both.
 */
@Mixin(CompressionEncoder.class)
public abstract class CompressionEncoderLimitMixin {
    @ModifyExpressionValue(method = "encode(Lio/netty/channel/ChannelHandlerContext;Lio/netty/buffer/ByteBuf;Lio/netty/buffer/ByteBuf;)V",
            at = @At(value = "CONSTANT", args = "intValue=" + PacketLimits.VANILLA_MAX_UNCOMPRESSED), require = 0)
    private int legacyconnector$maxUncompressed(int max) {
        return Math.max(max, PacketLimits.MAX_UNCOMPRESSED);
    }
}
