package legacyconnector.v1_12_2.net.minecraft.client.model;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2 evoker fangs: the limb swing is the bite's progress (0 to 1), in which the jaws come up out of the ground and snap shut. */
public class ModelEvokerFangs extends ModelBase {
    private final ModelRenderer base;
    private final ModelRenderer upperJaw;
    private final ModelRenderer lowerJaw;

    public ModelEvokerFangs() {
        base = new ModelRenderer(this, 0, 0);
        base.setRotationPoint(-5.0F, 22.0F, -5.0F);
        base.addBox(0.0F, 0.0F, 0.0F, 10, 12, 10);
        upperJaw = jaw(1.5F, -4.0F);
        lowerJaw = jaw(-1.5F, 4.0F);
    }

    private ModelRenderer jaw(float x, float z) {
        ModelRenderer jaw = new ModelRenderer(this, 40, 0);
        jaw.setRotationPoint(x, 22.0F, z);
        jaw.addBox(0.0F, 0.0F, 0.0F, 4, 14, 8);
        return jaw;
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        float shut = Math.min(limbSwing * 2.0F, 1.0F);
        float open = (1.0F - shut * shut * shut) * 0.35F * (float) Math.PI;
        upperJaw.rotateAngleZ = (float) Math.PI - open;
        lowerJaw.rotateAngleZ = (float) Math.PI + open;
        lowerJaw.rotateAngleY = (float) Math.PI;
        float height = 24.0F - (limbSwing + MathHelper.sin(limbSwing * 2.7F)) * 0.6F * 12.0F;
        for (ModelRenderer part : new ModelRenderer[] {base, upperJaw, lowerJaw}) {
            part.rotationPointY = height;
            part.render(scale);
        }
    }
}
