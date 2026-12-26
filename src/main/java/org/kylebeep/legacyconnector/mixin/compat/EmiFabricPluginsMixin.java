package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import org.kylebeep.legacyconnector.compat.fabric.RecipeViewerPlugins;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** PACK COMPAT (EMI): the plugins of translated Fabric mods ({@link RecipeViewerPlugins}). */
@Pseudo
@Mixin(targets = "dev.emi.emi.platform.neoforge.EmiAgnosNeoForge", remap = false)
public abstract class EmiFabricPluginsMixin {
    @ModifyReturnValue(method = "getPluginsAgnos", at = @At("RETURN"), remap = false, require = 0)
    private List<Object> legacyconnector$fabricPlugins(List<Object> plugins) {
        return RecipeViewerPlugins.emi(plugins);
    }
}
