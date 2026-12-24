package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.BlockItem1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A Forge 1.16.5 furnace subclass that overrides {@code getTotalCookTime()} (a faster machine) set its own cooking time; 1.17 asks a private static
 * method instead. A furnace marked {@link BlockItem1165.OwnCookTime} (forward stage A1 bridge) answers it with its override; every other furnace
 * keeps the game's answer.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceCookTime1165Mixin {
    @Inject(method = "getTotalCookTime(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;)I",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$ownCookTime1165(Level level, AbstractFurnaceBlockEntity furnace, CallbackInfoReturnable<Integer> cir) {
        if (furnace instanceof BlockItem1165.OwnCookTime own) cir.setReturnValue(own.getTotalCookTime());
    }
}
