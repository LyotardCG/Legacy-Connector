package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.19.2's {@code ArmorStandItem.randomizePose(stand, random)}: {@code useOn} called it on every stand it placed, after turning the stand and before
 * adding it to the level, and a mod's armor stand item overrode it to dress the new stand (UtilitiX's armed stand shows its arms, tags the stand and
 * applies its configured pose there). 1.19.3 removed the method and the call, so such an item placed a plain stand. The method is back (E row of
 * mixin-targets.tsv, so the mod's override and its super call link) and called where 1.19.2 called it. Its own body is empty: 1.19.2's base gave the
 * stand a small random head and body tilt, which 1.21.1's own stands no longer get either.
 */
@Mixin(ArmorStandItem.class)
public abstract class ArmorStandItemRandomizePose1192Mixin {
    /** 1.19.2's override point; empty here (see the class comment). */
    public void randomizePose(ArmorStand stand, RandomSource random) {
    }

    @Inject(method = "useOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private void legacyconnector$randomizePose(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir, @Local ArmorStand stand) {
        randomizePose(stand, context.getLevel().getRandom());
    }
}
