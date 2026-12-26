package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Render1144;

/**
 * 1.13's {@code LayerRenderer} was an interface; {@code RenderLayer} is a class. A mod's layer class extends this one instead (forward/1.13.2/mc-uninterfaces.txt)
 * and draws as a 1.14.4 layer does. Its method keeps its 1.13 id. Client only.
 */
public abstract class Layer1132 extends RenderLayer<Entity, EntityModel<Entity>> implements Render1144.OldLayer {
    protected Layer1132() {
        super(null);
    }

    /** {@code render(entity, limbSwing, limbSwingAmount, partialTicks, age, headYaw, headPitch, scale)}. */
    public abstract void func_177141_a(LivingEntity entity, float limbSwing, float limbSwingAmount, float partialTicks, float age, float headYaw, float headPitch, float scale);

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float partialTicks, float age, float headYaw, float headPitch, float scale) {
        if (entity instanceof LivingEntity living) func_177141_a(living, limbSwing, limbSwingAmount, partialTicks, age, headYaw, headPitch, scale);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, Entity entity, float limbSwing, float limbSwingAmount, float partialTicks, float age,
            float headYaw, float headPitch) {
        Render1144.layerRender(this, pose, buffers, light, entity, limbSwing, limbSwingAmount, partialTicks, age, headYaw, headPitch);
    }
}
