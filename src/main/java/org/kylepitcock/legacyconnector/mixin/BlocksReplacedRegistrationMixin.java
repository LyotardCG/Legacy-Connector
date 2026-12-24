package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.kylepitcock.legacyconnector.core.ReplacedRegistrations;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Each vanilla block registration in {@code Blocks}' static initializer: when a hook on {@code Blocks.register} answers another block than the one
 * vanilla built (a mod replacing a vanilla block by id), the built one is noted, so the block registry's freeze leaves it out
 * ({@link ReplacedRegistrations}).
 */
@Mixin(Blocks.class)
public abstract class BlocksReplacedRegistrationMixin {
    @WrapOperation(method = "<clinit>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Blocks;register(Ljava/lang/String;Lnet/minecraft/world/level/block/Block;)Lnet/minecraft/world/level/block/Block;"),
            require = 0)
    private static Block legacyconnector$noteReplaced(String id, Block block, Operation<Block> original) {
        return ReplacedRegistrations.note(block, original.call(id, block));
    }
}
