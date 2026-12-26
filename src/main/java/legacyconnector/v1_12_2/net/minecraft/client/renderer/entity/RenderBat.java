package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelBat;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityBat;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2 bat renderer: about a third of the model's size, bobbing in flight and a little lower while it hangs. */
public class RenderBat extends RenderLiving<EntityBat> {
    private static final ResourceLocation BAT_TEXTURES = new ResourceLocation("textures/entity/bat.png");

    public RenderBat(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelBat(), 0.25F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityBat entity) {
        return BAT_TEXTURES;
    }

    @Override
    protected void preRenderCallback(EntityBat entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(0.35F, 0.35F, 0.35F);
    }

    @Override
    protected void applyRotations(EntityBat entityLiving, float ageInTicks, float rotationYaw, float partialTicks) {
        GlStateManager.translate(0.0F, entityLiving.getIsBatHanging() ? -0.1F : MathHelper.cos(ageInTicks * 0.3F) * 0.1F, 0.0F);
        super.applyRotations(entityLiving, ageInTicks, rotationYaw, partialTicks);
    }
}
