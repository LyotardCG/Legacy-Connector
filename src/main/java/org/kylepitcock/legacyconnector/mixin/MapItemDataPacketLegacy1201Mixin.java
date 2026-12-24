package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyMapPacket1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts back the 1.20.1 {@code write(buf)} and buffer-constructor work points of the map data packet ({@link LegacyMapPacket1201}); applied before
 * mods' mixins (priority), which inject into them.
 */
@Mixin(value = ClientboundMapItemDataPacket.class, priority = 100)
public abstract class MapItemDataPacketLegacy1201Mixin implements LegacyMapPacket1201 {
    @Shadow
    @Final
    @Mutable
    public static StreamCodec<RegistryFriendlyByteBuf, ClientboundMapItemDataPacket> STREAM_CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void legacyconnector$wrapCodec(CallbackInfo ci) {
        STREAM_CODEC = LegacyMapPacket1201.wrap(STREAM_CODEC);
    }

    @Override
    public void write(FriendlyByteBuf buf) {
    }

    @Override
    public void lc$read(FriendlyByteBuf buf) {
    }
}
