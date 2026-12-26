package legacyconnector.v1_12_2.net.minecraft.client.model;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;

/** 1.12.2 dragon head block: the dragon's head and jaw; the limb swing opens and closes the jaw. */
public class ModelDragonHead extends ModelBase {
    private final ModelRenderer head;
    private final ModelRenderer jaw;

    public ModelDragonHead(float modelSize) {
        ModelDragon.mcc$texture(this);
        head = ModelDragon.mcc$head(this);
        jaw = head.childModels.get(0);
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        jaw.rotateAngleX = (float) (Math.sin(limbSwing * (float) Math.PI * 0.2F) + 1.0D) * 0.2F;
        head.rotateAngleY = netHeadYaw * 0.017453292F;
        head.rotateAngleX = headPitch * 0.017453292F;
        GlStateManager.translate(0.0F, -0.374375F, 0.0F);
        GlStateManager.scale(0.75F, 0.75F, 0.75F);
        head.render(scale);
    }
}
