package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Guardian;
import org.kylebeep.legacyconnector.util.TravelSide;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The server moves an older mod's entity whose class answers {@code isControlledByLocalInstance} itself, as up to 1.19.2 (see {@link TravelSide}): in
 * every {@code travel} of the game that asks it (dolphins and fish still ask {@code isEffectiveAi}).
 */
@Mixin({LivingEntity.class, FlyingMob.class, Turtle.class, Drowned.class, Guardian.class})
public abstract class LivingTravelSideMixin {
    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isControlledByLocalInstance()Z"), require = 0)
    private boolean legacyconnector$serverMovesToo(boolean steeredHere) {
        return TravelSide.moves((LivingEntity) (Object) this, steeredHere);
    }

    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/FlyingMob;isControlledByLocalInstance()Z"), require = 0)
    private boolean legacyconnector$serverMovesTooFlyingMob(boolean steeredHere) {
        return TravelSide.moves((LivingEntity) (Object) this, steeredHere);
    }

    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Guardian;isControlledByLocalInstance()Z"), require = 0)
    private boolean legacyconnector$serverMovesTooGuardian(boolean steeredHere) {
        return TravelSide.moves((LivingEntity) (Object) this, steeredHere);
    }

    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Drowned;isControlledByLocalInstance()Z"), require = 0)
    private boolean legacyconnector$serverMovesTooDrowned(boolean steeredHere) {
        return TravelSide.moves((LivingEntity) (Object) this, steeredHere);
    }

    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Turtle;isControlledByLocalInstance()Z"), require = 0)
    private boolean legacyconnector$serverMovesTooTurtle(boolean steeredHere) {
        return TravelSide.moves((LivingEntity) (Object) this, steeredHere);
    }
}
