package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook site (generic, {@code CoremodSites1122.RAINING_AT}): 1.12.2 coremods put a hook last in {@code World.isRainingAt} that answers for a
 * position (rain shelters). A no-op without such a hook.
 * <p>Priority 1100: a legacy mod overwrites {@code isRainingAt} (priority 1000), and Mixin refuses an injector of the same priority into it, which stops the game.
 */
@CoremodHook
@Mixin(value = Level.class, priority = 1100)
public abstract class LevelRainingAtHookMixin {
    @Inject(method = "isRainingAt", at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$coremodRainingAt(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!CoremodSites1122.RAINING_AT.listed()) return;
        boolean value = cir.getReturnValueZ();
        boolean changed = CoremodSites1122.raining((Level) (Object) this, pos, value);
        if (changed != value) cir.setReturnValue(changed);
    }
}
