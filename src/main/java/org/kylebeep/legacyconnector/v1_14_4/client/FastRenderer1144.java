package org.kylebeep.legacyconnector.v1_14_4.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Buffer1144;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Render1144;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BlockEntityRenderer1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Render1165;
import org.kylebeep.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;

/**
 * Forge 28's {@code TileEntityRendererFast} (gone in Forge 31): a renderer that writes block vertices into the buffer it is given. Forge drew all of them in one
 * batch; here each is drawn as Forge drew a single one, in the block's own space.
 */
public abstract class FastRenderer1144<T extends BlockEntity> extends BlockEntityRenderer1165<T> implements Render1144.OldBlockEntityRenderer {
    @Override
    @SuppressWarnings("unchecked")
    public final void render(BlockEntity blockEntity, double x, double y, double z, float partialTicks, int destroyStage) {
        Tesselator tesselator = Tesselator.getInstance();
        CompatBufferBuilder buffer = CompatBufferBuilder.of(tesselator);
        bindTexture(TextureAtlas.LOCATION_BLOCKS);
        // 1.14's BLOCK format had no normal
        Render1165.begin(buffer, 7, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);
        try {
            renderTileEntityFast((T) blockEntity, x, y, z, partialTicks, destroyStage, buffer);
        } finally {
            Buffer1144.offset(buffer, 0, 0, 0);
            org.kylebeep.legacyconnector.v1_16_5.client.DisplayLists1165.tesselatorEnd(tesselator);
        }
    }

    @Override
    public void render(T blockEntity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Render1144.blockEntityRender(this, blockEntity, partialTicks, pose, buffers, light, overlay);
    }

    public abstract void renderTileEntityFast(T blockEntity, double x, double y, double z, float partialTicks, int destroyStage, CompatBufferBuilder buffer);
}
