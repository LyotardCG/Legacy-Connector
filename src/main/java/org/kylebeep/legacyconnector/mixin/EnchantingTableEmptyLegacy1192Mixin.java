package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** 1.19.2's question whether the block between table and bookshelf is empty, asked instead of 1.21.1's tag only when a translated mixin hooks it. */
@Mixin(value = EnchantingTableBlock.class, priority = 100)
public abstract class EnchantingTableEmptyLegacy1192Mixin {
    @Unique
    private static byte legacyconnector$emptyPath;

    @WrapOperation(method = "isValidBookShelf", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean legacyconnector$empty(BlockState between, TagKey<Block> tag, Operation<Boolean> original, Level level, BlockPos table, BlockPos offset) {
        byte b = legacyconnector$emptyPath;
        if (b == 0) legacyconnector$emptyPath = b = LegacyHookTargets.hooked("net/minecraft/world/level/block/EnchantingTableBlock", "lc$emptyBetween",
                "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Z") ? (byte) 2 : (byte) 1;
        return b == 1 ? original.call(between, tag) : lc$emptyBetween(level, table, offset);
    }

    private static boolean lc$emptyBetween(Level level, BlockPos table, BlockPos offset) {
        return level.isEmptyBlock(table.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2));
    }
}
