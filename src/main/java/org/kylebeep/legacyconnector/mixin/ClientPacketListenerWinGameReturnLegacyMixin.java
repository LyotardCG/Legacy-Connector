package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import org.kylebeep.legacyconnector.core.WinGameReturn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A legacy mod's "game won, no credits" packet ({@link WinGameReturn}): 1.20.1's loading screen, which the new level's own replaces, not the end poem. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerWinGameReturnLegacyMixin {
    @Inject(method = "handleGameEvent", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;"
                    + "Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V"))
    private void legacyconnector$returnWithoutCredits(ClientboundGameEventPacket packet, CallbackInfo ci) {
        if (!WinGameReturn.is(packet)) return;
        Minecraft minecraft = Minecraft.getInstance();
        ((ClientPacketListener) (Object) this).send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        minecraft.setScreen(new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER));
        ci.cancel();
    }
}
