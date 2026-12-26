package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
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
 * The block entity half of {@link EntityRendererNullTypeMixin}.
 */
@Mixin(BlockEntityRenderers.class)
public abstract class BlockEntityRendererNullTypeMixin {
    @Unique
    private static final Logger legacyconnector$LOGGER = LoggerFactory.getLogger("LegacyConnector/Render");

    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void legacyconnector$noType(CallbackInfo ci, @Local(argsOnly = true) net.minecraft.world.level.block.entity.BlockEntityType<?> type) {
        if (type != null) return;
        legacyconnector$LOGGER.error("{} registered a renderer for a block entity type that does not exist (its registration failed earlier in this log); the renderer is left out",
                ModLoadingContext.get().getActiveNamespace());
        ci.cancel();
    }
}
