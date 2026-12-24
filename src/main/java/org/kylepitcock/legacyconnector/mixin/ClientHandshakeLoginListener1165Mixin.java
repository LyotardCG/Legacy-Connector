package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.login.ClientboundGameProfilePacket;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.LoginListener1165;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Remembers the client's login listener when the login ends (the game profile arrives and the connection moves to the configuration phase): Forge 36 login
 * payloads, which now arrive in that phase, saw it as the connection's listener ({@link LoginListener1165}).
 */
@Mixin(ClientHandshakePacketListenerImpl.class)
public abstract class ClientHandshakeLoginListener1165Mixin {
    @Shadow
    @Final
    private Connection connection;

    @Inject(method = "handleGameProfile", at = @At("HEAD"))
    private void legacyconnector$rememberLoginListener(ClientboundGameProfilePacket packet, CallbackInfo ci) {
        LoginListener1165.loggedIn(connection, (ClientHandshakePacketListenerImpl) (Object) this);
    }
}
