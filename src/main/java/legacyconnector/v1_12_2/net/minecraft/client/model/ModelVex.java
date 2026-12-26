package legacyconnector.v1_12_2.net.minecraft.client.model;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityVex;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHandSide;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2 vex: a biped with one tail for its legs and two wings, on a 64x64 texture (the game's vex has another model and texture since 1.19.3). */
public class ModelVex extends ModelBiped {
    protected ModelRenderer leftWing;
    protected ModelRenderer rightWing;

    public ModelVex() {
        this(0.0F);
    }

    public ModelVex(float modelSize) {
        super(modelSize, 0.0F, 64, 64);
        bipedLeftLeg.showModel = false;
        bipedHeadwear.showModel = false;
        bipedRightLeg = new ModelRenderer(this, 32, 0);
        bipedRightLeg.addBox(-1.0F, -1.0F, -2.0F, 6, 10, 4, 0.0F);
        bipedRightLeg.setRotationPoint(-1.9F, 12.0F, 0.0F);
        rightWing = new ModelRenderer(this, 0, 32);
        rightWing.addBox(-20.0F, 0.0F, 0.0F, 20, 12, 1);
        leftWing = new ModelRenderer(this, 0, 32);
        leftWing.mirror = true;
        leftWing.addBox(0.0F, 0.0F, 0.0F, 20, 12, 1);
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        super.render(entityIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        rightWing.render(scale);
        leftWing.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn) {
        super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor, entityIn);
        EntityVex vex = (EntityVex) entityIn;
        if (vex.isCharging()) (vex.getPrimaryHand() == EnumHandSide.RIGHT ? bipedRightArm : bipedLeftArm).rotateAngleX = 3.7699115F;
        bipedRightLeg.rotateAngleX += (float) Math.PI / 5F;
        for (ModelRenderer wing : new ModelRenderer[] {rightWing, leftWing}) {
            wing.rotationPointY = 1.0F;
            wing.rotationPointZ = 2.0F;
            wing.rotateAngleX = 0.47123894F;
        }
        rightWing.rotateAngleY = 0.47123894F + MathHelper.cos(ageInTicks * 0.8F) * (float) Math.PI * 0.05F;
        leftWing.rotateAngleY = -rightWing.rotateAngleY;
        rightWing.rotateAngleZ = 0.47123894F;
        leftWing.rotateAngleZ = -0.47123894F;
    }

    public int getModelVersion() {
        return 23;
    }
}
