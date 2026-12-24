package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.kylepitcock.legacyconnector.v1_6_4.bridge.HandlerOverrides164;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A 1.6.4 mod's connection handler subclass that overrides a packet method gets the packet ({@link HandlerOverrides164}); the host's handling
 * runs inside the override's super call. After the activity hooks (priority), which then skip the inner pass. A no-op for every player whose
 * legacy handler overrides nothing.
 */
@Mixin(value = ServerGamePacketListenerImpl.class, priority = 1100)
public abstract class ServerGamePacketLegacyHandlerMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyFlying(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (HandlerOverrides164.move(player, (ServerGamePacketListenerImpl) (Object) this, packet)) ci.cancel();
    }

    @Inject(method = "handleUseItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyUse(ServerboundUseItemPacket packet, CallbackInfo ci) {
        if (HandlerOverrides164.use(player, (ServerGamePacketListenerImpl) (Object) this, packet)) ci.cancel();
    }

    @Inject(method = "handleUseItemOn", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyPlace(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
        if (HandlerOverrides164.useOn(player, (ServerGamePacketListenerImpl) (Object) this, packet)) ci.cancel();
    }

    @Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacy_handlePlayerAction(net.minecraft.network.protocol.game.ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (HandlerOverrides164.packet(player, packet, () -> self.handlePlayerAction(packet))) ci.cancel();
    }

    @Inject(method = "handleSetCarriedItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacy_handleSetCarriedItem(net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (HandlerOverrides164.packet(player, packet, () -> self.handleSetCarriedItem(packet))) ci.cancel();
    }

    @Inject(method = "handleAnimate", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacy_handleAnimate(net.minecraft.network.protocol.game.ServerboundSwingPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (HandlerOverrides164.packet(player, packet, () -> self.handleAnimate(packet))) ci.cancel();
    }

    @Inject(method = "handlePlayerCommand", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacy_handlePlayerCommand(net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (HandlerOverrides164.packet(player, packet, () -> self.handlePlayerCommand(packet))) ci.cancel();
    }

    @Inject(method = "handleInteract", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacy_handleInteract(net.minecraft.network.protocol.game.ServerboundInteractPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (HandlerOverrides164.packet(player, packet, () -> self.handleInteract(packet))) ci.cancel();
    }

    @Inject(method = "handleClientCommand", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacy_handleClientCommand(net.minecraft.network.protocol.game.ServerboundClientCommandPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (HandlerOverrides164.packet(player, packet, () -> self.handleClientCommand(packet))) ci.cancel();
    }

    @Inject(method = "handleContainerClose", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacy_handleContainerClose(net.minecraft.network.protocol.game.ServerboundContainerClosePacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (HandlerOverrides164.packet(player, packet, () -> self.handleContainerClose(packet))) ci.cancel();
    }

    @Inject(method = "handleContainerButtonClick", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacy_handleContainerButtonClick(net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (HandlerOverrides164.packet(player, packet, () -> self.handleContainerButtonClick(packet))) ci.cancel();
    }

    @Inject(method = "handlePlayerAbilities", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacy_handlePlayerAbilities(net.minecraft.network.protocol.game.ServerboundPlayerAbilitiesPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (HandlerOverrides164.packet(player, packet, () -> self.handlePlayerAbilities(packet))) ci.cancel();
    }

    @Inject(method = "handlePlayerInput", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacy_handlePlayerInput(net.minecraft.network.protocol.game.ServerboundPlayerInputPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (HandlerOverrides164.packet(player, packet, () -> self.handlePlayerInput(packet))) ci.cancel();
    }
}
