package legacyconnector.vb1_7_3.net.minecraft.client.render.entity;

import legacyconnector.vb1_7_3.net.minecraft.client.render.Tessellator;
import legacyconnector.vb1_7_3.net.minecraft.entity.Entity;
import legacyconnector.vb1_7_3.org.lwjgl.opengl.GL11;

/**
 * Beta 1.7.3 {@code RenderSnowball}: a tile of the item sheet, half a block wide, that always faces the camera. A hosted thrown entity gets
 * the item of that tile from {@code ProjectileTexturesB173}; this draws the entities that are hosted some other way.
 */
public class ProjectileEntityRenderer extends EntityRenderer {
    private int itemTextureId;

    public ProjectileEntityRenderer(int itemTextureId) {
        this.itemTextureId = itemTextureId;
    }

    @Override public void render(Entity entity, double x, double y, double z, float yaw, float partial) {
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glEnable(32826);
        GL11.glScalef(0.5F, 0.5F, 0.5F);
        bindTexture("/gui/items.png");
        double left = (itemTextureId % 16) / 16.0, right = left + 1 / 16.0;
        double top = (itemTextureId / 16) / 16.0, bottom = top + 1 / 16.0;
        GL11.glRotatef(180 - dispatcher.yaw, 0, 1, 0);
        GL11.glRotatef(-dispatcher.pitch, 1, 0, 0);
        Tessellator tessellator = Tessellator.INSTANCE;
        tessellator.startQuads();
        tessellator.normal(0, 1, 0);
        tessellator.vertex(-0.5, -0.25, 0, left, bottom);
        tessellator.vertex(0.5, -0.25, 0, right, bottom);
        tessellator.vertex(0.5, 0.75, 0, right, top);
        tessellator.vertex(-0.5, 0.75, 0, left, top);
        tessellator.draw();
        GL11.glDisable(32826);
        GL11.glPopMatrix();
    }
}
