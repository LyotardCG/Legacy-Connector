package org.kylebeep.legacyconnector.mixin;

import com.mojang.serialization.Lifecycle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.kylebeep.legacyconnector.v1_18_2.client.WorldLoads1182;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A new world passes 1.18.2's {@code Minecraft.doLoadLevel} before its folder is made ({@link WorldLoads1182}); a stopped one is created when the mod goes on. */
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldDoLoadLevelLegacy1182Mixin {
    @Shadow
    @Final
    WorldCreationUiState uiState;

    @Shadow
    private void createNewWorld(PrimaryLevelData.SpecialWorldProperty special, LayeredRegistryAccess<RegistryLayer> registries, Lifecycle lifecycle) {
        throw new AssertionError();
    }

    @Inject(method = "createNewWorld", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$passDoLoadLevel(PrimaryLevelData.SpecialWorldProperty special, LayeredRegistryAccess<RegistryLayer> registries, Lifecycle lifecycle,
            CallbackInfo ci) {
        WorldLoads1182.Host host = (WorldLoads1182.Host) Minecraft.getInstance();
        if (!host.legacyconnector$worldLoads().pass(host, this.uiState.getTargetFolder(), true, asks -> this.createNewWorld(special, registries, lifecycle))) ci.cancel();
    }
}
