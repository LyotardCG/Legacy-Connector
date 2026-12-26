package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MenuDistance1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The distance at which an old mod's menu closes is the one of its version ({@link MenuDistance1201}); every other menu keeps the game's. */
@Mixin(AbstractContainerMenu.class)
public abstract class MenuDistance1201Mixin {
    @WrapOperation(method = "lambda$stillValid$0", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;canInteractWithBlock(Lnet/minecraft/core/BlockPos;D)Z"), require = 0)
    private static boolean legacyconnector$oldDistance(Player player, BlockPos pos, double slack, Operation<Boolean> original) {
        return MenuDistance1201.asked() ? MenuDistance1201.within(player, pos, 8) : original.call(player, pos, slack);
    }
}
