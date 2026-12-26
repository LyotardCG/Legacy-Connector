package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyStepSound1192;
import org.spongepowered.asm.mixin.Mixin;

/** Players had no {@code playStepSound} of their own in 1.19.2: the hooks of Entity's are asked with the block the player stands on. */
@Mixin(Player.class)
public abstract class PlayerStepSoundLegacy1192Mixin {
    @WrapMethod(method = "playStepSound")
    private void legacyconnector$oldStep(BlockPos pos, BlockState state, Operation<Void> original) {
        BlockState asked = ((Player) (Object) this).isInWater() ? state : ((LegacyStepSound1192) this).legacyconnector$askStepSound(pos, state);
        if (asked != null) original.call(pos, asked);
    }
}
