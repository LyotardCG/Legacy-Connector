package legacyconnector.v1_12_2.net.minecraft.client.model;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityArmorStand;
import legacyconnector.v1_12_2.net.minecraft.util.math.Rotations;

/** 1.12.2 armour of an armour stand: a biped that takes the stand's poses. Posed with anything else it keeps the angles it has. */
public class ModelArmorStandArmor extends ModelBiped {
    public ModelArmorStandArmor() {
        this(0.0F);
    }

    public ModelArmorStandArmor(float modelSize) {
        this(modelSize, 64, 32);
    }

    protected ModelArmorStandArmor(float modelSize, int textureWidthIn, int textureHeightIn) {
        super(modelSize, 0.0F, textureWidthIn, textureHeightIn);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn) {
        if (!(entityIn instanceof EntityArmorStand stand)) return;
        mcc$pose(bipedHead, stand.getHeadRotation());
        bipedHead.setRotationPoint(0.0F, 1.0F, 0.0F);
        mcc$pose(bipedBody, stand.getBodyRotation());
        mcc$pose(bipedLeftArm, stand.getLeftArmRotation());
        mcc$pose(bipedRightArm, stand.getRightArmRotation());
        mcc$pose(bipedLeftLeg, stand.getLeftLegRotation());
        bipedLeftLeg.setRotationPoint(1.9F, 11.0F, 0.0F);
        mcc$pose(bipedRightLeg, stand.getRightLegRotation());
        bipedRightLeg.setRotationPoint(-1.9F, 11.0F, 0.0F);
        copyModelAngles(bipedHead, bipedHeadwear);
    }

    static void mcc$pose(ModelRenderer part, Rotations degrees) {
        part.rotateAngleX = 0.017453292F * degrees.getX();
        part.rotateAngleY = 0.017453292F * degrees.getY();
        part.rotateAngleZ = 0.017453292F * degrees.getZ();
    }
}
