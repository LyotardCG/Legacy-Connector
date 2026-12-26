package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * 1.7.10's fireball renderer (ghast and blaze fireballs, mod fireballs registered with it): the fire charge icon as one flat face turned to the
 * viewer, {@code field_77002_a} blocks wide (2.0 large, 0.5 small). Its full light is the entity's own answer ({@code getBrightnessForRender}).
 */
public class RenderFireball extends Render {
    private final float field_77002_a;

    public RenderFireball(float scale) {
        this.field_77002_a = scale;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        IIcon icon = legacyconnector.v1_7_10.net.minecraft.init.Items.fire_charge.getIconFromDamage(0);
        if (icon == null) return;
        GL11.glPushMatrix();
        bindEntityTexture(entity);
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glEnable(0x803A); // GL_RESCALE_NORMAL
        GL11.glScalef(field_77002_a, field_77002_a, field_77002_a);
        RenderSnowball.mcc$face(this, Tessellator.mcc$get$instance(), icon);
        GL11.glDisable(0x803A);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TextureMap.locationItemsTexture;
    }
}
