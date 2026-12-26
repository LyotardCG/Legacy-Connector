package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.OpenGlHelper;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityPainting;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyEntityRenderer1122;
import org.kylebeep.legacyconnector.v1_12_2.client.PaintingDraw1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.Host1122;

/**
 * 1.12.2 painting renderer. A painting of the world is drawn by the modern renderer; a mod's own one, or one made only to be drawn (a tile
 * entity renderer keeps an EntityPainting it made before a world was open and sets its art per tile), shows the art of that name, in one light for
 * the whole picture (1.12.2 took the light of each block behind it).
 */
public class RenderPainting extends Render<EntityPainting> {
    /** 1.12's sheet of all paintings; the game has one file per painting now, the layer composes the sheet. */
    private static final ResourceLocation KRISTOFFER_PAINTING_TEXTURE = new ResourceLocation("textures/painting/paintings_kristoffer_zetterstrand.png");

    public RenderPainting(RenderManager renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public void doRender(EntityPainting entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (org.kylebeep.legacyconnector.v1_12_2.entity.Hosts1122.overrides(getClass(), "renderPainting", EntityPainting.class, int.class, int.class, int.class, int.class)) {
            mcc$doRender(entity, x, y, z, entityYaw, partialTicks);
            return;
        }
        if (entity.mcc$entity != null && !(entity.mcc$entity instanceof Host1122)) {
            LegacyEntityRenderer1122.drawModern(entity.mcc$entity, x, y, z, entityYaw, partialTicks);
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(180.0F - entityYaw, 0.0F, 1.0F, 0.0F);
        PaintingDraw1122.draw(EntityPainting.mcc$get$art(entity).mcc$variant());
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    /** 1.12's way, for a renderer with a painting of its own: one unit is a pixel of the painting while {@link #renderPainting} draws. */
    private void mcc$doRender(EntityPainting entity, double x, double y, double z, float entityYaw, float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(180.0F - entityYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.enableRescaleNormal();
        bindEntityTexture(entity);
        EntityPainting.EnumArt art = EntityPainting.mcc$get$art(entity);
        GlStateManager.scale(0.0625F, 0.0625F, 0.0625F);
        if (renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(getTeamColor(entity));
        }
        renderPainting(entity, art.sizeX, art.sizeY, art.offsetX, art.offsetY);
        if (renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    /** Draws the painting around the origin; the sizes and the place on the sheet are the art's, so its modern picture is drawn. */
    private void renderPainting(EntityPainting painting, int width, int height, int textureU, int textureV) {
        setLightmap(painting, 0.0F, 0.0F);
        GlStateManager.pushMatrix();
        GlStateManager.scale(16.0F, 16.0F, 16.0F);
        PaintingDraw1122.draw(EntityPainting.mcc$get$art(painting).mcc$variant());
        GlStateManager.popMatrix();
    }

    /** Sets the light at a point of the painting, given in pixels from its middle. */
    private void setLightmap(EntityPainting painting, float xOffset, float yOffset) {
        double x = EntityPainting.mcc$get$posX(painting);
        double z = EntityPainting.mcc$get$posZ(painting);
        EnumFacing facing = EntityPainting.mcc$get$facingDirection(painting);
        double along = xOffset / 16.0F;
        if (facing == EnumFacing.NORTH) x += along;
        if (facing == EnumFacing.SOUTH) x -= along;
        if (facing == EnumFacing.WEST) z -= along;
        if (facing == EnumFacing.EAST) z += along;
        BlockPos at = new BlockPos(MathHelper.floor(x), MathHelper.floor(EntityPainting.mcc$get$posY(painting) + yOffset / 16.0F), MathHelper.floor(z));
        int light = renderManager.world.getCombinedLight(at, 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        GlStateManager.color(1.0F, 1.0F, 1.0F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityPainting entity) {
        return KRISTOFFER_PAINTING_TEXTURE;
    }
}
