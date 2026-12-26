package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.Varint21FrameDecoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Network frames may be longer than 2 MiB: the length prefix is a plain VarInt, vanilla only refuses to read more than 3 of its bytes.
 * Legacy content makes some configuration-phase packets (registries, tags) larger than that; see {@link Varint21LengthFieldPrependerMixin}.
 */
@Mixin(Varint21FrameDecoder.class)
public abstract class Varint21FrameDecoderMixin {
    @ModifyExpressionValue(method = "decode", at = @At(value = "CONSTANT", args = "intValue=3"), require = 0)
    private static int legacyconnector$lengthBytes(int max) {
        return Math.max(max, 5);
    }

    @ModifyExpressionValue(method = "<init>", at = @At(value = "CONSTANT", args = "intValue=3"), require = 0)
    private static int legacyconnector$helperSize(int size) {
        return Math.max(size, 5);
    }
}
