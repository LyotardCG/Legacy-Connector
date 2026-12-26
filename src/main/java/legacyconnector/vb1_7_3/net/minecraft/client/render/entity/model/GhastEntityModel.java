package legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model;

import legacyconnector.vb1_7_3.net.minecraft.client.model.ModelPart;

/** Beta 1.7.3 {@code ModelGhast}: a cube of 16 with nine tentacles, whose lengths come from a fixed seed. */
public class GhastEntityModel extends EntityModel {
    ModelPart root;
    ModelPart[] tentacles = new ModelPart[9];

    public GhastEntityModel() {
        root = new ModelPart(0, 0);
        root.addCuboid(-8, -8, -8, 16, 16, 16);
        root.setPivot(0, 8, 0);
        java.util.Random lengths = new java.util.Random(1660L);
        for (int i = 0; i < tentacles.length; i++) {
            tentacles[i] = new ModelPart(0, 0);
            float x = ((i % 3 - i / 3 % 2 * 0.5F + 0.25F) / 2.0F * 2.0F - 1.0F) * 5.0F;
            float z = (i / 3 / 2.0F * 2.0F - 1.0F) * 5.0F;
            tentacles[i].addCuboid(-1, 0, -1, 2, lengths.nextInt(7) + 8, 2);
            tentacles[i].setPivot(x, 15, z);
        }
    }

    @Override
    public void setAngles(float limb, float amount, float age, float headYaw, float headPitch, float scale) {
        for (int i = 0; i < tentacles.length; i++) tentacles[i].pitch = 0.2F * (float) Math.sin(age * 0.3F + i) + 0.4F;
    }

    @Override
    public void render(float limb, float amount, float age, float headYaw, float headPitch, float scale) {
        setAngles(limb, amount, age, headYaw, headPitch, scale);
        root.render(scale);
        for (ModelPart tentacle : tentacles) tentacle.render(scale);
    }
}
