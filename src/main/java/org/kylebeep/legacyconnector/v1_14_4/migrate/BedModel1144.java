package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Parts1165;

/** 1.14's {@code BedModel}: both halves of a bed and its four legs; 1.15 moved the parts into the bed renderer. */
public class BedModel1144 extends Model {
    private final ModelPart headPiece = part(0, 0, 0.0F, 0.0F, 0.0F, 16, 16, 6);
    private final ModelPart footPiece = part(0, 22, 0.0F, 0.0F, 0.0F, 16, 16, 6);
    private final ModelPart[] legs = {part(50, 0, 0.0F, 6.0F, -16.0F, 3, 3, 3), part(50, 6, 0.0F, 6.0F, 0.0F, 3, 3, 3),
            part(50, 12, -16.0F, 6.0F, -16.0F, 3, 3, 3), part(50, 18, -16.0F, 6.0F, 0.0F, 3, 3, 3)};

    public BedModel1144() {
        super(Model1144.renderType());
        float quarter = (float) Math.PI / 2.0F;
        for (ModelPart leg : legs) leg.xRot = quarter;
        legs[1].zRot = quarter;
        legs[2].zRot = quarter * 3.0F;
        legs[3].zRot = quarter * 2.0F;
    }

    private static ModelPart part(int u, int v, float x, float y, float z, int w, int h, int d) {
        ModelPart part = Parts1165.create(64, 64, u, v);
        Parts1165.addBox(part, x, y, z, w, h, d, 0.0F);
        return part;
    }

    public void render() {
        Model1144.render(headPiece, 0.0625F);
        Model1144.render(footPiece, 0.0625F);
        for (ModelPart leg : legs) Model1144.render(leg, 0.0625F);
    }

    /** Shows the head half or the foot half, each with its two legs. */
    public void preparePiece(boolean head) {
        headPiece.visible = head;
        footPiece.visible = !head;
        legs[0].visible = !head;
        legs[1].visible = head;
        legs[2].visible = !head;
        legs[3].visible = head;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        headPiece.render(pose, buffer, light, overlay, color);
        footPiece.render(pose, buffer, light, overlay, color);
        for (ModelPart leg : legs) leg.render(pose, buffer, light, overlay, color);
    }
}
