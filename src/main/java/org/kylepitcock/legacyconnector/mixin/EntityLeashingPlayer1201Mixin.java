package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.player.Player;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MixinTargetCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1 {@code Mob.canBeLeashed(Player)} was asked with the player using a lead; 1.21.1 asks {@code canBeLeashed()} through
 * {@code canHaveALeashAttachedToIt()} here, its one caller. The player is held for that call, so 1.20.1 mods' injectors of the old method (moved by
 * the row in {@code mixin-targets.tsv}) get it ({@link MixinTargetCompat#leashingPlayer}).
 */
@Mixin(Entity.class)
public abstract class EntityLeashingPlayer1201Mixin {
    @WrapOperation(method = "interact", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Leashable;canHaveALeashAttachedToIt()Z"))
    private boolean legacyconnector$withLeashingPlayer(Leashable leashable, Operation<Boolean> original, Player player, InteractionHand hand) {
        Player outer = MixinTargetCompat.LEASHING.get();
        MixinTargetCompat.LEASHING.set(player);
        try {
            return original.call(leashable);
        } finally {
            if (outer == null) MixinTargetCompat.LEASHING.remove();
            else MixinTargetCompat.LEASHING.set(outer);
        }
    }
}
