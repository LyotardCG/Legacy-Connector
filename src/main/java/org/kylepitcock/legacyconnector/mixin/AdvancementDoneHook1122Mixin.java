package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.advancements.AdvancementProgress;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122b;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Coremod hook site (generic, {@code CoremodSitesGame1122b.ADVANCEMENT_DONE}): 1.12.2's AdvancementProgress.isDone, first thing, is 1.21's. */
@CoremodHook
@Mixin(AdvancementProgress.class)
public class AdvancementDoneHook1122Mixin {
    @Inject(method = "isDone()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$coremodAdvancementDone(CallbackInfoReturnable<Boolean> cir) {
        Boolean done = CoremodSitesGame1122b.advancementDone((AdvancementProgress) (Object) this);
        if (done != null) cir.setReturnValue(done);
    }
}
