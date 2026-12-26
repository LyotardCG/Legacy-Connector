package org.kylebeep.legacyconnector.mixin;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.v1_13_2.migrate.OldFields1132;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The bed a player slept in last and the height a mod draws a sleeping player at (1.13). Applied only with a 1.13.2 mod ({@code LegacyMixinPlugin}). */
@Mixin(Player.class)
public abstract class PlayerOldFields1132Mixin implements OldFields1132.OfPlayer {
    @Unique
    private BlockPos legacyconnector$bed;
    @Unique
    private float legacyconnector$sleepOffsetY;

    @Override
    public BlockPos legacyconnector$bed() {
        return legacyconnector$bed;
    }

    @Override
    public void legacyconnector$setBed(BlockPos pos) {
        legacyconnector$bed = pos;
    }

    @Override
    public float legacyconnector$sleepOffsetY() {
        return legacyconnector$sleepOffsetY;
    }

    @Override
    public void legacyconnector$setSleepOffsetY(float offset) {
        legacyconnector$sleepOffsetY = offset;
    }

    @Inject(method = "startSleepInBed", at = @At("RETURN"))
    private void legacyconnector$remembersBed(BlockPos pos, CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        if (((Player) (Object) this).isSleeping()) legacyconnector$bed = pos;
    }
}
