package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.client.model.EntityModel;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Model1144;

/** 1.13's {@code setRotationAngles(6 floats, entity)}: 1.14 put the entity first. An override is called from the 1.21.1 method, through {@link Model1144}, which
 * remembers the arguments for the model's old {@code render}. Client only. */
public final class Model1132 {
    private Model1132() {}

    /** A 1.13.2 model class that overrides {@code setRotationAngles}. */
    public interface OldAngles {
        void func_78087_a(float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, float scale, Entity entity);
    }

    /** The 1.21.1 {@code setupAnim(entity, 5 floats)} of a 1.13.2 model. */
    public static void setupAnim(Object model, Entity entity, float limbSwing, float amount, float age, float headYaw, float headPitch) {
        Model1144.setupAnim(model, entity, limbSwing, amount, age, headYaw, headPitch);
        if (model instanceof OldAngles old) old.func_78087_a(limbSwing, amount, age, headYaw, headPitch, 0.0625F, entity);
    }

    public static void superSetupAnim(Object model, float limbSwing, float amount, float age, float headYaw, float headPitch, float scale, Entity entity) {
        Model1144.superSetupAnim(model, entity, limbSwing, amount, age, headYaw, headPitch, scale);
    }

    public static void callSetupAnim(EntityModel<?> model, float limbSwing, float amount, float age, float headYaw, float headPitch, float scale, Entity entity) {
        Model1144.callSetupAnim(model, entity, limbSwing, amount, age, headYaw, headPitch, scale);
    }
}
