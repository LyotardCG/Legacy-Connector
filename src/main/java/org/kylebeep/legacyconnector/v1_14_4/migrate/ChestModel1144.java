package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Parts1165;

/** 1.14's {@code ChestModel} (lid, box and lock as parts), which mods' chest renderers drew themselves; 1.15 moved the parts into the chest renderer. */
public class ChestModel1144 extends Model {
    protected ModelPart lid;
    protected ModelPart bottom;
    protected ModelPart lock;

    public ChestModel1144() {
        this(64, 14);
    }

    protected ChestModel1144(int textureWidth, int width) {
        super(Model1144.renderType());
        lid = part(textureWidth, 0, 0, 0.0F, -5.0F, -14.0F, width, 5, 14, 1.0F, 7.0F, 15.0F);
        lock = part(textureWidth, 0, 0, -1.0F, -2.0F, -15.0F, 2, 4, 1, 1.0F + width / 2.0F, 7.0F, 15.0F);
        bottom = part(textureWidth, 0, 19, 0.0F, 0.0F, 0.0F, width, 10, 14, 1.0F, 6.0F, 1.0F);
    }

    private static ModelPart part(int textureWidth, int u, int v, float x, float y, float z, int w, int h, int d, float px, float py, float pz) {
        ModelPart part = Parts1165.create(textureWidth, 64, u, v);
        Parts1165.addBox(part, x, y, z, w, h, d, 0.0F);
        part.setPos(px, py, pz);
        return part;
    }

    /** Draws the chest with the texture the renderer bound; the lock turns with the lid. */
    public void render() {
        lock.xRot = lid.xRot;
        Model1144.render(lid, 0.0625F);
        Model1144.render(lock, 0.0625F);
        Model1144.render(bottom, 0.0625F);
    }

    public ModelPart getLid() {
        return lid;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        lock.xRot = lid.xRot;
        lid.render(pose, buffer, light, overlay, color);
        lock.render(pose, buffer, light, overlay, color);
        bottom.render(pose, buffer, light, overlay, color);
    }
}
