package org.kylebeep.legacyconnector.mixin;

import java.util.function.Predicate;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.kylebeep.legacyconnector.v1_15_2.migrate.WallStates1152;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A wall's blockstate variant that says {@code north=true} as before 1.16 ({@link WallStates1152}). */
@Mixin(BlockStateModelLoader.class)
public abstract class OldWallVariant1152Mixin {
    @Shadow
    private static Predicate<BlockState> predicate(StateDefinition<Block, BlockState> states, String variant) {
        throw new AssertionError();
    }

    @Inject(method = "predicate", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$oldWallSides(StateDefinition<Block, BlockState> states, String variant,
            CallbackInfoReturnable<Predicate<BlockState>> cir) {
        WallStates1152.Variant old = WallStates1152.variant(states, variant);
        // the rest holds no old side any more; its test comes first, it makes sure of the block
        if (old != null) cir.setReturnValue(predicate(states, old.rest()).and(old.sides()));
    }
}
