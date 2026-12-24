package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.resources.model.ModelBakery;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The game logs a model that failed to bake with the exception's own text only ("Unable to bake model: ..."): a mod that wraps the failure (a model
 * library's "exception while baking block model of type ...") hides what went wrong. The innermost cause is logged with its stack too, once per
 * distinct cause in a resource load ({@code ModelBakeryFailureCauses}), so a defect in a translated mod's model code can be told from the log.
 */
@Mixin(ModelBakery.class)
public abstract class ModelBakeryFailureCauseMixin {
    @WrapOperation(method = "lambda$bakeModels$6", require = 0, at = @At(value = "INVOKE",
            target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"))
    private void legacyconnector$cause(Logger logger, String message, Object model, Object exception, Operation<Void> original) {
        original.call(logger, message, model, exception);
        if (exception instanceof Throwable t) org.kylepitcock.legacyconnector.client.ModelBakeryFailureCauses.report(model, t);
    }
}
