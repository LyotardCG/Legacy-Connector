package legacyconnector.vb1_7_3.net.minecraft.client.render.entity;

import legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.GhastEntityModel;
import legacyconnector.vb1_7_3.net.minecraft.entity.LivingEntity;
import legacyconnector.vb1_7_3.net.minecraft.entity.mob.GhastEntity;
import legacyconnector.vb1_7_3.org.lwjgl.opengl.GL11;

/** Beta 1.7.3 {@code RenderGhast}: four and a half times the model's size, wider and flatter while it charges a shot. */
public class GhastEntityRenderer extends LivingEntityRenderer {
    public GhastEntityRenderer() {
        super(new GhastEntityModel(), 0.5F);
    }

    protected void applyScale(GhastEntity entity, float partial) {
        float charge = (entity.lastChargeTime + (entity.chargeTime - entity.lastChargeTime) * partial) / 20.0F;
        if (charge < 0.0F) charge = 0.0F;
        charge = 1.0F / (charge * charge * charge * charge * charge * 2.0F + 1.0F);
        float tall = (8.0F + charge) / 2.0F, wide = (8.0F + 1.0F / charge) / 2.0F;
        GL11.glScalef(wide, tall, wide);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    protected void applyScale(LivingEntity entity, float partial) {
        if (entity instanceof GhastEntity ghast) applyScale(ghast, partial);
    }
}
