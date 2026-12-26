package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import org.kylebeep.legacyconnector.v1_20_1.client.FailedMenus1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A hosted mod's menu opened by the game's own packet that cannot be built stays closed ({@link FailedMenus1201}). */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerFailedMenu1201Mixin {
    @WrapOperation(method = "handleOpenScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/MenuScreens;create("
            + "Lnet/minecraft/world/inventory/MenuType;Lnet/minecraft/client/Minecraft;ILnet/minecraft/network/chat/Component;)V"))
    private void legacyconnector$failedMenu(MenuType<?> type, Minecraft minecraft, int window, Component title, Operation<Void> open) {
        FailedMenus1201.open(type, () -> open.call(type, minecraft, window, title));
    }
}
