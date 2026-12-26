package org.kylebeep.legacyconnector.mixin;

import java.util.function.Predicate;
import net.minecraft.client.renderer.block.model.multipart.KeyValueCondition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import org.kylebeep.legacyconnector.v1_15_2.migrate.WallStates1152;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A multipart wall model whose {@code when} says {@code "north": "true"} as before 1.16 ({@link WallStates1152}). */
@Mixin(KeyValueCondition.class)
public abstract class OldWallCondition1152Mixin {
    @Inject(method = "getBlockStatePredicate", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$oldWallSide(StateDefinition<Block, BlockState> states, Property<?> property, String value,
            CallbackInfoReturnable<Predicate<BlockState>> cir) {
        Predicate<BlockState> side = WallStates1152.side(property, value);
        if (side != null) cir.setReturnValue(side);
    }
}
