package legacyconnector.v1_12_2.compat.botania;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.Render;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.kylepitcock.legacyconnector.core.crossversion.CrossReflect;

/**
 * 1.12.2's base renderer of sparks, for add-ons' own sparks (1.7.10 Botania's renders through 1.7.10's renderer): the spark icon facing the
 * camera, pulsing in size and alpha, with an optional spinning icon in front; the same transforms and quad as 1.12.2 Botania's.
 */
public abstract class RenderSparkBase<T extends Entity> extends Render<T> {
    private static final VertexFormat POSITION_TEX_LMAP_NORMAL = new VertexFormat().addElement(DefaultVertexFormats.POSITION_3F)
            .addElement(DefaultVertexFormats.TEX_2F).addElement(DefaultVertexFormats.TEX_2S).addElement(DefaultVertexFormats.NORMAL_3B);

    public RenderSparkBase(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(T entity, double x, double y, double z, float yaw, float partialTicks) {
        TextureAtlasSprite base = getBaseIcon(entity);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, (float) z);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.alphaFunc(516, 0.05F);
        double time = ticksInGame() + partialTicks;
        time += new Random(entity.getEntityId()).nextInt();
        float a = 0.1F + (entity.isInvisible() ? 0 : 1) * 0.8F;
        GlStateManager.color(1F, 1F, 1F, (0.7F + 0.3F * (float) (Math.sin(time / 5.0) + 0.5) * 2) * a);
        float scale = 0.75F + 0.1F * (float) Math.sin(time / 10.0);
        GlStateManager.scale(scale, scale, scale);
        bindEntityTexture(entity);
        Tessellator tess = Tessellator.getInstance();
        GlStateManager.pushMatrix();
        GlStateManager.rotate(180F - renderManager.playerViewY, 0F, 1F, 0F);
        GlStateManager.rotate(-renderManager.playerViewX, 1F, 0F, 0F);
        renderIcon(tess, base);
        TextureAtlasSprite spinning = getSpinningIcon(entity);
        if (spinning != null) {
            GlStateManager.translate(-0.02F + (float) Math.sin(time / 20.0) * 0.2F, 0.24F + (float) Math.cos(time / 20.0) * 0.2F, 0.005F);
            GlStateManager.scale(0.2F, 0.2F, 0.2F);
            colorSpinningIcon(entity, a);
            renderIcon(tess, spinning);
        }
        GlStateManager.popMatrix();
        GlStateManager.color(1F, 1F, 1F, 1F);
        renderCallback(entity, partialTicks);
        GlStateManager.disableBlend();
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    protected TextureAtlasSprite getBaseIcon(T entity) {
        return MiscellaneousIcons.INSTANCE.sparkWorldIcon;
    }

    protected void colorSpinningIcon(T entity, float alpha) {}

    protected TextureAtlasSprite getSpinningIcon(T entity) {
        return null;
    }

    protected void renderCallback(T entity, float partialTicks) {}

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }

    private void renderIcon(Tessellator tess, TextureAtlasSprite icon) {
        if (icon == null) return;
        float minU = icon.getMinU(), maxU = icon.getMaxU(), minV = icon.getMinV(), maxV = icon.getMaxV();
        float size = 1F, halfWidth = 0.5F, quarterHeight = 0.25F;
        tess.getBuffer().begin(7, POSITION_TEX_LMAP_NORMAL);
        tess.getBuffer().pos(0F - halfWidth, 0F - quarterHeight, 0).tex(minU, maxV).lightmap(240, 240).normal(0F, 1F, 0F).endVertex();
        tess.getBuffer().pos(size - halfWidth, 0F - quarterHeight, 0).tex(maxU, maxV).lightmap(240, 240).normal(0F, 1F, 0F).endVertex();
        tess.getBuffer().pos(size - halfWidth, size - quarterHeight, 0).tex(maxU, minV).lightmap(240, 240).normal(0F, 1F, 0F).endVertex();
        tess.getBuffer().pos(0F - halfWidth, size - quarterHeight, 0).tex(minU, minV).lightmap(240, 240).normal(0F, 1F, 0F).endVertex();
        tess.draw();
    }

    /** 1.7.10 Botania's client tick count, the clock of its own sparks' pulse. */
    private static int ticksInGame() {
        return CrossReflect.getStatic("vazkii.botania.client.core.handler.ClientTickHandler", "ticksInGame") instanceof Integer i ? i : 0;
    }
}
