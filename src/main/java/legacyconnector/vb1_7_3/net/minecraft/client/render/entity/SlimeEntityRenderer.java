package legacyconnector.vb1_7_3.net.minecraft.client.render.entity;

import legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.EntityModel;
import legacyconnector.vb1_7_3.net.minecraft.entity.LivingEntity;
import legacyconnector.vb1_7_3.net.minecraft.entity.mob.SlimeEntity;
import legacyconnector.vb1_7_3.org.lwjgl.opengl.GL11;

/** Beta 1.7.3 {@code RenderSlime}: the body with its face, the see-through shell over it, both as large as the slime and squashed by its hop. */
public class SlimeEntityRenderer extends LivingEntityRenderer {
    private EntityModel innerModel;

    public SlimeEntityRenderer(EntityModel model, EntityModel shell, float radius) {
        super(model, radius);
        innerModel = shell;
    }

    protected boolean bindTexture(SlimeEntity entity, int pass, float partial) {
        if (pass == 0) {
            setDecorationModel(innerModel);
            GL11.glEnable(2977);
            GL11.glEnable(3042);
            GL11.glBlendFunc(770, 771);
            return true;
        }
        if (pass == 1) {
            GL11.glDisable(3042);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
        return false;
    }

    protected void applyScale(SlimeEntity entity, float partial) {
        int size = entity.getSize();
        float stretch = (entity.lastStretch + (entity.stretch - entity.lastStretch) * partial) / (size * 0.5F + 1.0F);
        float wide = 1.0F / (stretch + 1.0F);
        GL11.glScalef(wide * size, 1.0F / wide * size, wide * size);
    }

    @Override
    protected boolean bindTexture(LivingEntity entity, int pass, float partial) {
        return entity instanceof SlimeEntity slime && bindTexture(slime, pass, partial);
    }

    @Override
    protected void applyScale(LivingEntity entity, float partial) {
        if (entity instanceof SlimeEntity slime) applyScale(slime, partial);
    }
}
