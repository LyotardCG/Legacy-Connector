package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import org.kylepitcock.legacyconnector.v1_20_1.LegacyServices1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Legacy ModLauncher services (1.20.1 service jars, {@link LegacyServices1201}) run where Forge ran them: before the game reads its options. Minecraft's
 * constructor builds {@code Options} before mods load; the services run just before that. No-op without such services.
 */
@Mixin(Minecraft.class)
public abstract class ClientLegacyServicesMixin {
    @Inject(method = "<init>", at = @At(value = "NEW", target = "net/minecraft/client/Options"), require = 0)
    private void legacyconnector$runLegacyServices(CallbackInfo ci) {
        LegacyServices1201.runEarly();
    }
}
