package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.block.model.BlockModelDefinition;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.kylebeep.legacyconnector.core.client.ForeignMultiparts;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A multipart blockstate file that a hosted 1.8 to 1.12.2 block's states cannot answer does not replace the translated one ({@link ForeignMultiparts}). */
@Mixin(BlockStateModelLoader.class)
public abstract class ForeignMultipartMixin {
    @WrapOperation(method = "loadBlockStateDefinitions", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/model/BlockModelDefinition;isMultiPart()Z"))
    private boolean legacyconnector$skipOldMultipart(BlockModelDefinition file, Operation<Boolean> original,
            @Local(argsOnly = true) StateDefinition<Block, BlockState> states) {
        boolean multipart = original.call(file);
        return multipart && (!(states.getOwner() instanceof Legacy1122Block) || ForeignMultiparts.readable(file, states));
    }
}
