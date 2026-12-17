package org.kylepitcock.legacyconnector.mixin;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Until 1.16 nothing checked a block entity type's block list, and Forge 1.16 mods often built their types with none
 * ({@code BlockEntityType.Builder.of(MyTile::new).build(null)}). Since 1.17 the block entity constructor refuses a state whose block the type does not
 * list, so such a type could never make its block entity. A type without any block accepts every state, as before; a type that lists blocks is checked as
 * always (a type with no block cannot have been made to be valid for anything, so no working type changes).
 */
@Mixin(BlockEntityType.class)
public abstract class BlockEntityTypeNoBlocks1165Mixin {
    @Shadow @Final private Set<Block> validBlocks;

    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$noBlocksAcceptsAll(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (validBlocks.isEmpty()) cir.setReturnValue(true);
    }
}
