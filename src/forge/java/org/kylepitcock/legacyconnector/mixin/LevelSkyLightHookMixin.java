package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Upstream's BlockAndTintGetterSkyLightHookMixin for chunk meshing: this Mixin version cannot inject into an interface, so the region overrides its method. */
@Mixin(net.minecraft.client.renderer.chunk.RenderChunkRegion.class)
public abstract class LevelSkyLightHookMixin implements BlockAndTintGetter {
    @Shadow
    @org.spongepowered.asm.mixin.Final
    protected Level level;

    // shortcut: only chunk meshing asks the hook, not light read straight from the client level (entities); add it when a coremod needs it
    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        int light = getLightEngine().getLayerListener(layer).getLightValue(pos); // the interface's own body: Mixin 0.8.5 breaks BlockAndTintGetter.super
        return layer == LightLayer.SKY && CoremodSites.Client.SKY_LIGHT.listed() ? CoremodSites.Client.skyLight(level, pos, light) : light;
    }
}
