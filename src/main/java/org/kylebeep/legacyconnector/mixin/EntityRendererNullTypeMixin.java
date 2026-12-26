package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.renderer.entity.EntityRenderers;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraftforge.fml.ModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A renderer registered for no entity type at all is left out. A mod whose entity types failed to register still registers their renderers, with null; the map of all
 * renderers cannot be built with that key ("null key in entry"), so every resource reload failed and the game stayed on its loading screen (#742).
 */
@Mixin(EntityRenderers.class)
public abstract class EntityRendererNullTypeMixin {
    @Unique
    private static final Logger legacyconnector$LOGGER = LoggerFactory.getLogger("LegacyConnector/Render");

    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void legacyconnector$noType(CallbackInfo ci, @Local(argsOnly = true) net.minecraft.world.entity.EntityType<?> type) {
        if (type != null) return;
        legacyconnector$LOGGER.error("{} registered a renderer for an entity type that does not exist (its registration failed earlier in this log); the renderer is left out",
                ModLoadingContext.get().getActiveNamespace());
        ci.cancel();
    }
}
