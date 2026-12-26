package legacyconnector.v1_12_2.net.minecraft.client.model;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMagmaCube;

/** 1.12.2 magma cube: a small core in eight slices that spread as it jumps. */
public class ModelMagmaCube extends ModelBase {
    ModelRenderer[] segments = new ModelRenderer[8];
    ModelRenderer core;

    public ModelMagmaCube() {
        for (int i = 0; i < segments.length; i++) {
            // the third and fourth slice have places of their own on the texture (the eyes)
            segments[i] = i == 2 ? new ModelRenderer(this, 24, 10) : i == 3 ? new ModelRenderer(this, 24, 19) : new ModelRenderer(this, 0, i);
            segments[i].addBox(-4.0F, 16 + i, -4.0F, 8, 1, 8);
        }
        core = new ModelRenderer(this, 0, 16);
        core.addBox(-2.0F, 18.0F, -2.0F, 4, 4, 4);
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entitylivingbaseIn, float limbSwing, float limbSwingAmount, float partialTickTime) {
        EntityMagmaCube cube = (EntityMagmaCube) entitylivingbaseIn;
        float before = EntityMagmaCube.mcc$get$prevSquishFactor(cube);
        float squish = Math.max(0.0F, before + (EntityMagmaCube.mcc$get$squishFactor(cube) - before) * partialTickTime);
        for (int i = 0; i < segments.length; i++) segments[i].rotationPointY = -(4 - i) * squish * 1.7F;
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        core.render(scale);
        for (ModelRenderer segment : segments) segment.render(scale);
    }
}
