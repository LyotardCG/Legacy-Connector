package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.client.HoledSprites;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The block atlas also holds the copies of {@link HoledSprites}. */
@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderHoledSpritesMixin {
    @Shadow
    @Final
    private ResourceLocation location;

    @ModifyVariable(method = "stitch", at = @At("HEAD"), argsOnly = true, require = 0)
    private List<SpriteContents> legacyconnector$holedSprites(List<SpriteContents> contents) {
        return HoledSprites.withCopies(location, contents);
    }
}
