package legacyconnector.v1_12_2.net.minecraft.client.model;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;

/** 1.12.2 guardian: a cube with twelve spikes that draw in, an eye that follows what it looks at and a tail of three parts. */
public class ModelGuardian extends ModelBase {
    /** Per spike: its angles (in half turns) around x, y and z, and its place on the body's edges. */
    private static final float[][] SPINES = {
            {1.75F, 0.0F, 0.0F, 0.0F, -8.0F, 8.0F}, {0.25F, 0.0F, 0.0F, 0.0F, -8.0F, -8.0F}, {0.0F, 0.0F, 0.25F, 8.0F, -8.0F, 0.0F},
            {0.0F, 0.0F, 1.75F, -8.0F, -8.0F, 0.0F}, {0.5F, 0.25F, 0.0F, -8.0F, 0.0F, -8.0F}, {0.5F, 1.75F, 0.0F, 8.0F, 0.0F, -8.0F},
            {0.5F, 1.25F, 0.0F, 8.0F, 0.0F, 8.0F}, {0.5F, 0.75F, 0.0F, -8.0F, 0.0F, 8.0F}, {1.25F, 0.0F, 0.0F, 0.0F, 8.0F, 8.0F},
            {0.75F, 0.0F, 0.0F, 0.0F, 8.0F, -8.0F}, {0.0F, 0.0F, 0.75F, 8.0F, 8.0F, 0.0F}, {0.0F, 0.0F, 1.25F, -8.0F, 8.0F, 0.0F}};

    private final ModelRenderer guardianBody;
    private final ModelRenderer guardianEye;
    private final ModelRenderer[] guardianSpines;
    private final ModelRenderer[] guardianTail;

    public ModelGuardian() {
        textureWidth = 64;
        textureHeight = 64;
        guardianBody = new ModelRenderer(this);
        guardianBody.setTextureOffset(0, 0).addBox(-6.0F, 10.0F, -8.0F, 12, 12, 16);
        guardianBody.setTextureOffset(0, 28).addBox(-8.0F, 10.0F, -6.0F, 2, 12, 12);
        guardianBody.setTextureOffset(0, 28).addBox(6.0F, 10.0F, -6.0F, 2, 12, 12, true);
        guardianBody.setTextureOffset(16, 40).addBox(-6.0F, 8.0F, -6.0F, 12, 2, 12);
        guardianBody.setTextureOffset(16, 40).addBox(-6.0F, 22.0F, -6.0F, 12, 2, 12);
        guardianSpines = new ModelRenderer[SPINES.length];
        for (int i = 0; i < guardianSpines.length; i++) {
            guardianSpines[i] = new ModelRenderer(this, 0, 0);
            guardianSpines[i].addBox(-1.0F, -4.5F, -1.0F, 2, 9, 2);
            guardianBody.addChild(guardianSpines[i]);
        }
        guardianEye = new ModelRenderer(this, 8, 0);
        guardianEye.addBox(-1.0F, 15.0F, 0.0F, 2, 2, 1);
        guardianBody.addChild(guardianEye);
        guardianTail = new ModelRenderer[] {new ModelRenderer(this, 40, 0), new ModelRenderer(this, 0, 54), new ModelRenderer(this)};
        guardianTail[0].addBox(-2.0F, 14.0F, 7.0F, 4, 4, 8);
        guardianTail[1].addBox(0.0F, 14.0F, 0.0F, 3, 3, 7);
        guardianTail[2].setTextureOffset(41, 32).addBox(0.0F, 14.0F, 0.0F, 2, 2, 6);
        guardianTail[2].setTextureOffset(25, 19).addBox(1.0F, 10.5F, 3.0F, 1, 9, 9);
        guardianBody.addChild(guardianTail[0]);
        guardianTail[0].addChild(guardianTail[1]);
        guardianTail[1].addChild(guardianTail[2]);
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        guardianBody.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn) {
        EntityGuardian guardian = (EntityGuardian) entityIn;
        float partialTicks = ageInTicks - Entity.mcc$get$ticksExisted(guardian);
        guardianBody.rotateAngleY = netHeadYaw * 0.017453292F;
        guardianBody.rotateAngleX = headPitch * 0.017453292F;
        float drawnIn = (1.0F - guardian.getSpikesAnimation(partialTicks)) * 0.55F;
        for (int i = 0; i < guardianSpines.length; i++) {
            ModelRenderer spine = guardianSpines[i];
            float[] at = SPINES[i];
            spine.rotateAngleX = (float) Math.PI * at[0];
            spine.rotateAngleY = (float) Math.PI * at[1];
            spine.rotateAngleZ = (float) Math.PI * at[2];
            float out = 1.0F + MathHelper.cos(ageInTicks * 1.5F + i) * 0.01F - drawnIn;
            spine.rotationPointX = at[3] * out;
            spine.rotationPointY = 16.0F + at[4] * out;
            spine.rotationPointZ = at[5] * out;
        }
        guardianEye.rotationPointZ = -8.25F;
        Entity seen = guardian.hasTargetedEntity() ? guardian.getTargetedEntity() : Minecraft.getMinecraft().getRenderViewEntity();
        if (seen != null) {
            Vec3d to = seen.getPositionEyes(0.0F);
            Vec3d from = guardian.getPositionEyes(0.0F);
            guardianEye.rotationPointY = to.y - from.y > 0.0D ? 0.0F : 1.0F;
            Vec3d look = guardian.getLook(0.0F);
            // how far to the side of its look the target is
            Vec3d side = new Vec3d(from.x - to.x, 0.0D, from.z - to.z).normalize().rotateYaw((float) Math.PI / 2F);
            double aside = new Vec3d(look.x, 0.0D, look.z).dotProduct(side);
            guardianEye.rotationPointX = MathHelper.sqrt((float) Math.abs(aside)) * 2.0F * (float) Math.signum(aside);
        }
        guardianEye.showModel = true;
        float wag = MathHelper.sin(guardian.getTailAnimation(partialTicks)) * (float) Math.PI;
        guardianTail[0].rotateAngleY = wag * 0.05F;
        guardianTail[1].rotateAngleY = wag * 0.1F;
        guardianTail[1].setRotationPoint(-1.5F, 0.5F, 14.0F);
        guardianTail[2].rotateAngleY = wag * 0.15F;
        guardianTail[2].setRotationPoint(0.5F, 0.5F, 6.0F);
    }
}
