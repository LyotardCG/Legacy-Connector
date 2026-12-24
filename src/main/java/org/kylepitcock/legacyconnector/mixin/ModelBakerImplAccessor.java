package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.resources.model.ModelBakery;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The bakery a model baker belongs to (its outer instance): 1.16-1.19.2 model code was handed the bakery, 1.21.1's is handed its baker. */
@Mixin(ModelBakery.ModelBakerImpl.class)
public interface ModelBakerImplAccessor {
    @Accessor("this$0")
    ModelBakery legacyconnector$getBakery();
}
