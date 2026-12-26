package org.kylebeep.legacyconnector.v1_14_4.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.kylebeep.legacyconnector.v1_14_4.migrate.ClientLeftovers1144;

/** 1.14's {@code EndCrystalModel(size, withBase)}: the crystal's two glass cubes and its core, turning; 1.15 moved it into the renderer. */
public class EndCrystalModel1144 extends EntityModel<Entity> {
    private static final Quaternionf TILT = new Quaternionf().setAngleAxis((float) (Math.PI / 3.0), (float) Math.sin(Math.PI / 4.0), 0.0F, (float) Math.sin(Math.PI / 4.0));

    private final ModelPart glass;
    private final ModelPart cube;
    private final ModelPart base;
    private float turn;
    private float height;

    public EndCrystalModel1144(float size, boolean withBase) {
        ModelPart root = EndCrystalRenderer.createBodyLayer().bakeRoot();
        glass = root.getChild("glass");
        cube = root.getChild("cube");
        base = withBase ? root.getChild("base") : null;
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float turn, float height, float headYaw, float headPitch) {
        this.turn = turn;
        this.height = height;
    }

    /** {@code render(entity, limbSwing, turn, height, headYaw, headPitch, scale)} under the texture the mod bound. */
    public void render(Entity entity, float limbSwing, float turn, float height, float headYaw, float headPitch, float scale) {
        setupAnim(entity, limbSwing, turn, height, headYaw, headPitch);
        ClientLeftovers1144.drawAtOnce((pose, out) -> draw(pose, out, scale * 16.0F, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, -1));
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int color) {
        draw(pose, out, 1.0F, light, overlay, color);
    }

    private void draw(PoseStack pose, VertexConsumer out, float unit, int light, int overlay, int color) {
        pose.pushPose();
        pose.scale(2.0F, 2.0F, 2.0F);
        pose.translate(0.0F, -0.5F, 0.0F);
        if (base != null) part(base, pose, out, unit, light, overlay, color);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.translate(0.0F, 0.8F + height, 0.0F);
        pose.mulPose(TILT);
        part(glass, pose, out, unit, light, overlay, color);
        pose.scale(0.875F, 0.875F, 0.875F);
        pose.mulPose(TILT);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        part(glass, pose, out, unit, light, overlay, color);
        pose.scale(0.875F, 0.875F, 0.875F);
        pose.mulPose(TILT);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        part(cube, pose, out, unit, light, overlay, color);
        pose.popPose();
    }

    /** The scale of 1.14's parts applied to their boxes only, not to the moves between them. */
    private static void part(ModelPart part, PoseStack pose, VertexConsumer out, float unit, int light, int overlay, int color) {
        pose.pushPose();
        if (Mth.abs(unit - 1.0F) > 1.0E-4F) pose.scale(unit, unit, unit);
        part.render(pose, out, light, overlay, color);
        pose.popPose();
    }
}
