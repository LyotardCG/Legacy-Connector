package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Up to 1.18.2 {@code MultiPlayerGameMode.sendBlockAction(action, pos, face)} sent every start, stop and end of breaking a block; 1.21.1 sends the
 * first and last through {@code startPrediction} and the others in place. The method is put back ({@code E} row of
 * {@code forward/1.20.1/mixin-targets.tsv}) and, only when a translated mixin hooks it, sends those packets: the packet 1.21.1 made, with its sequence.
 */
@Mixin(value = MultiPlayerGameMode.class, priority = 100)
public abstract class SendBlockActionLegacy1182Mixin {
    @Shadow
    @Final
    private ClientPacketListener connection;

    /** 0 not asked yet, 1 nobody hooks the method, 2 a translated mixin does. */
    @Unique
    private static byte legacyconnector$path;

    /** The packet {@link #sendBlockAction} is to send; null when a mod calls it itself. */
    @Unique
    private Packet<?> legacyconnector$action;

    @WrapOperation(method = {"startPrediction", "startDestroyBlock", "stopDestroyBlock"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void legacyconnector$send(ClientPacketListener listener, Packet<?> packet, Operation<Void> send) {
        if (legacyconnector$path == 0) legacyconnector$path = LegacyHookTargets.hooked("net/minecraft/client/multiplayer/MultiPlayerGameMode", "sendBlockAction",
                "(Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)V") ? (byte) 2 : (byte) 1;
        if (legacyconnector$path == 1 || !(packet instanceof ServerboundPlayerActionPacket action)) {
            send.call(listener, packet);
            return;
        }
        this.legacyconnector$action = packet;
        try {
            this.sendBlockAction(action.getAction(), action.getPos(), action.getDirection());
        } finally {
            this.legacyconnector$action = null;
        }
    }

    private void sendBlockAction(ServerboundPlayerActionPacket.Action action, BlockPos pos, Direction face) {
        Packet<?> packet = this.legacyconnector$action;
        this.connection.send(packet != null ? packet : new ServerboundPlayerActionPacket(action, pos, face));
    }
}
