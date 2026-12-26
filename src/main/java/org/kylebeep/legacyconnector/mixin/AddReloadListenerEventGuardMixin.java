package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Server data loaders that translated mods add are guarded: one that throws no longer fails the whole data reload (and with it creating
 * or joining a world). See {@link org.kylebeep.legacyconnector.core.event.GuardedReloadListeners}.
 */
@Mixin(targets = "net.minecraftforge.event.AddReloadListenerEvent")
public abstract class AddReloadListenerEventGuardMixin {
    @ModifyVariable(method = "addListener", at = @At("HEAD"), argsOnly = true, require = 0, remap = false)
    private PreparableReloadListener legacyconnector$guard(PreparableReloadListener listener) {
        return org.kylebeep.legacyconnector.core.event.GuardedReloadListeners.guard(listener);
    }
}
