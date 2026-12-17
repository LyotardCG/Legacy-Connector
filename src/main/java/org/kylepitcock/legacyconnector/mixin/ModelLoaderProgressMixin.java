package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.kylepitcock.legacyconnector.client.ModelLoaderProgress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The "ModelLoader: blocks" bar of the legacy loading screen ({@link ModelLoaderProgress}). */
@Mixin(BlockStateModelLoader.class)
public abstract class ModelLoaderProgressMixin {
    @Inject(method = "loadAllBlockStates", at = @At("HEAD"), require = 0)
    private void legacyconnector$blocksBegin(CallbackInfo ci) {
        ModelLoaderProgress.begin("blocks", BuiltInRegistries.BLOCK.size());
    }

    @WrapOperation(method = "loadAllBlockStates", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/BlockStateModelLoader;loadBlockStateDefinitions(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/world/level/block/state/StateDefinition;)V"))
    private void legacyconnector$blockStep(BlockStateModelLoader self, ResourceLocation id, StateDefinition<Block, BlockState> states, Operation<Void> original) {
        ModelLoaderProgress.step(id);
        original.call(self, id, states);
    }

    @Inject(method = "loadAllBlockStates", at = @At("RETURN"), require = 0)
    private void legacyconnector$blocksEnd(CallbackInfo ci) {
        ModelLoaderProgress.end();
    }
}
