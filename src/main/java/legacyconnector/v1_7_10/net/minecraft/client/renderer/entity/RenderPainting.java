package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityPainting;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.v1_7_10.client.PaintingQuads;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * 1.7.10's painting renderer. A painting of the world is drawn by the modern renderer of the entity behind it; a painting with no modern one (made
 * by a mod without a world, only to draw it, or a mod's subclass) is drawn as 1.7.10 did, from the composed painting sheet, in the light set by the caller.
 */
public class RenderPainting extends Render {
    private static final ResourceLocation SHEET = new ResourceLocation("textures/painting/paintings_kristoffer_zetterstrand.png");

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (!(entity instanceof EntityPainting painting) || !mcc$drawsItself(entity)) {
            RenderModernEntity.INSTANCE.doRender(entity, x, y, z, yaw, partialTicks);
            return;
        }
        EntityPainting.EnumArt art = EntityPainting.mcc$get$art(painting);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(yaw, 0.0F, 1.0F, 0.0F);
        GL11.glEnable(0x803A); // GL_RESCALE_NORMAL
        bindTexture(SHEET);
        GL11.glScalef(0.0625F, 0.0625F, 0.0625F);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        Tessellator t = Tessellator.mcc$get$instance();
        t.startDrawingQuads();
        PaintingQuads.emit(art.sizeX, art.sizeY, art.offsetX, art.offsetY, (vx, vy, vz, u, v, nx, ny, nz) -> {
            t.setNormal(nx, ny, nz);
            t.addVertexWithUV(vx, vy, vz, u, v);
        });
        t.draw();
        GL11.glDisable(0x803A);
        GL11.glPopMatrix();
    }

    /** Whether no modern painting stands behind the entity. */
    static boolean mcc$drawsItself(Entity entity) {
        return entity.mcc$entity == null || entity.mcc$entity instanceof org.kylebeep.legacyconnector.v1_7_10.entity.LegacyHost;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return SHEET;
    }
}
