package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** A GeckoLib 4.8 {@code ItemArmorGeoLayer} that picks the buffer of a vanilla armor piece itself. */
public interface GeckoArmorBuffer {
    VertexConsumer getArmorBuffer(MultiBufferSource buffers, RenderType type, ResourceLocation texture, boolean glint);
}
