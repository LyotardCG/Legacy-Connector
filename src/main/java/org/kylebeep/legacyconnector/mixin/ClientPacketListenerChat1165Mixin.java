package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ChatLine1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What the player sends goes through the put-back {@code LocalPlayer.chat} of 1.18.2 and older first ({@link ChatLine1165}). */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerChat1165Mixin {
    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$chatLine1165(String message, CallbackInfo ci) {
        if (ChatLine1165.route((ClientPacketListener) (Object) this, message)) ci.cancel();
    }

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$commandLine1165(String command, CallbackInfo ci) {
        if (ChatLine1165.route((ClientPacketListener) (Object) this, "/" + command)) ci.cancel();
    }

    @Inject(method = "sendUnsignedCommand", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$clickedLine1165(String command, CallbackInfoReturnable<Boolean> cir) {
        Boolean sent = ChatLine1165.routeUnsigned((ClientPacketListener) (Object) this, "/" + command);
        if (sent != null) cir.setReturnValue(sent);
    }
}
