package org.kylepitcock.legacyconnector.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesNet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Coremod hook sites (generic, {@code CoremodSitesNet.Client}): 1.7.10 coremods watch the play connection's join, close, block change, chunk data
 * and multi block change packets ({@code NetHandlerPlayClient}, 1.21's {@code ClientPacketListener}). The packets they get are 1.7.10 packet objects
 * built from what the 1.21 packet changed; the packet places run on the game thread, after the packet was applied. A no-op without such a hook.
 */
@CoremodHook
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerHook1710Mixin {
    private static final String ENSURE = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;"
            + "Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V";

    @Inject(method = "handleLogin", at = @At(value = "INVOKE", target = ENSURE, shift = At.Shift.AFTER), require = 0)
    private void legacyconnector$coremod1710JoinStart(ClientboundLoginPacket packet, CallbackInfo ci) {
        if (CoremodSitesNet.Client.JOIN_START.listed()) CoremodSitesNet.Client.joinStart();
    }

    @Inject(method = "close", at = @At("HEAD"), require = 0)
    private void legacyconnector$coremod1710ConnectionClosed(CallbackInfo ci) {
        if (CoremodSitesNet.Client.CONNECTION_CLOSED.listed()) CoremodSitesNet.Client.connectionClosed();
    }

    @Inject(method = "handleBlockUpdate", at = @At("TAIL"), require = 0)
    private void legacyconnector$coremod1710BlockChanged(ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
        if (CoremodSitesNet.Client.BLOCK_CHANGED.listed()) CoremodSitesNet.Client.blockChanged(packet.getPos());
    }

    @Inject(method = "handleLevelChunkWithLight", at = @At("TAIL"), require = 0)
    private void legacyconnector$coremod1710ChunkData(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        if (CoremodSitesNet.Client.CHUNK_DATA.listed()) CoremodSitesNet.Client.chunkData(packet.getX(), packet.getZ());
    }

    @Inject(method = "handleChunkBlocksUpdate", at = @At("TAIL"), require = 0)
    private void legacyconnector$coremod1710MultiBlockChanged(ClientboundSectionBlocksUpdatePacket packet, CallbackInfo ci) {
        if (!CoremodSitesNet.Client.MULTI_BLOCK_CHANGED.listed()) return;
        List<BlockPos> changed = new ArrayList<>();
        packet.runUpdates((pos, state) -> changed.add(pos.immutable()));
        CoremodSitesNet.Client.multiBlockChanged(changed);
    }
}
