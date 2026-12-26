package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.animal.horse.ZombieHorse;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OldBody1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The size of a legacy mod's mob whose game class has numbers of its own in 1.21.1 ({@link OldBody1201#size}): a baby takes the game animal's small box, a slime no
 * longer the 0.255 its 2.04 wide type was made for, a phantom grows by other steps. Also what {@code super.getDimensions(pose)} answers a mod's override.
 */
@Mixin({Chicken.class, Cow.class, Fox.class, Panda.class, Turtle.class, AbstractChestedHorse.class, Horse.class, Llama.class, SkeletonHorse.class, ZombieHorse.class,
        Phantom.class, Slime.class, Zombie.class, ZombifiedPiglin.class, Piglin.class})
public abstract class OwnSizeOldBody1201Mixin {
    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$size(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        EntityDimensions size = OldBody1201.size((LivingEntity) (Object) this);
        if (size != null) cir.setReturnValue(size);
    }
}
