package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.SimpleReloadInstance;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ReloadOrder1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A loader a 1.16 mod put before one of the game's runs there ({@link ReloadOrder1165}). */
@Mixin(SimpleReloadInstance.class)
public abstract class ReloadOrderMixin {
    @ModifyVariable(method = "create", at = @At("HEAD"), argsOnly = true, require = 0)
    private static List<PreparableReloadListener> legacyconnector$order(List<PreparableReloadListener> listeners) {
        return ReloadOrder1165.order(listeners);
    }
}
