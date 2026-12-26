package legacyconnector.vb1_7_3.net.minecraft.client.render.block.entity;

import legacyconnector.vb1_7_3.net.minecraft.client.model.ModelPart;

/** Beta 1.7.3 {@code ModelSign}: the board and the stick a standing sign has. */
public class SignModel {
    public ModelPart root = new ModelPart(0, 0);
    public ModelPart stick = new ModelPart(0, 14);

    public SignModel() {
        root.addCuboid(-12, -14, -1, 24, 12, 2, 0);
        stick.addCuboid(-1, -2, -1, 2, 14, 2, 0);
    }

    public void render() {
        root.render(1 / 16F);
        stick.render(1 / 16F);
    }
}
