package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import org.kylebeep.legacyconnector.compat.fabric.RecipeViewerPlugins;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** PACK COMPAT (JEI): the plugins of translated Fabric mods ({@link RecipeViewerPlugins}). */
@Pseudo
@Mixin(targets = "mezz.jei.neoforge.startup.ForgePluginFinder", remap = false)
public abstract class JeiFabricPluginsMixin {
    @ModifyReturnValue(method = "getModPlugins", at = @At("RETURN"), remap = false, require = 0)
    private static List<Object> legacyconnector$fabricPlugins(List<Object> plugins) {
        return RecipeViewerPlugins.jei(plugins);
    }
}
