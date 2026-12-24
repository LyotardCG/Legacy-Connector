package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemBasedSteering;
import net.minecraft.world.entity.ItemSteerable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * 1.19.2's item-steered riding ({@code ItemSteerable}: pigs, striders and mods' own steerable mounts). A steerable mob's {@code travel} called the
 * interface's default {@code travel(mob, steering, input)}, which turned the mob to its rider, ran the boost and moved it through the mob's own
 * {@code travelWithInput} at its {@code getSteeringSpeed}. 1.19.4 moved riding into {@code LivingEntity.travelRidden} and removed the three methods,
 * so a mod mob's call of the default threw and the mob could not move at all. The default is answered here; the mod's two methods are reached through
 * the interfaces below, which the mob's class implements (mark rows of the 1.19.2 mc-bridges table; 1.21.1's Strider gets them from
 * StriderSteer1192Mixin).
 */
public final class Steer1192 {
    private Steer1192() {
    }

    /** A 1.19.2 steerable mob's {@code travelWithInput(input)}: its plain movement (usually {@code super.travel(input)}). */
    public interface Travel {
        void travelWithInput(Vec3 input);
    }

    /** A 1.19.2 steerable mob's {@code getSteeringSpeed()}: its speed while ridden. */
    public interface Speed {
        float getSteeringSpeed();
    }

    /**
     * 1.19.2 {@code ItemSteerable.travel(mob, steering, input)}. The step height and flying speed it set are what 1.21.1 answers for a mob ridden by
     * a player anyway ({@code LivingEntity.maxUpStep}, {@code getFlyingSpeed}), and 1.21.1's {@code aiStep} drops the position interpolation of a
     * locally controlled mob itself, so those lines are left out.
     */
    public static boolean travel(ItemSteerable self, Mob mob, ItemBasedSteering steering, Vec3 input) {
        if (!mob.isAlive()) return false;
        Entity rider = mob.getControllingPassenger();
        if (mob.isVehicle() && rider instanceof Player) {
            mob.setYRot(rider.getYRot());
            mob.yRotO = mob.getYRot();
            mob.setXRot(rider.getXRot() * 0.5F);
            mob.yBodyRot = mob.getYRot();
            mob.yHeadRot = mob.getYRot();
            steering.tickBoost();
            if (mob.isControlledByLocalInstance()) {
                float speed = self instanceof Speed s ? s.getSteeringSpeed() : mob.getSpeed();
                mob.setSpeed(speed * steering.boostFactor());
                travelWithInput(self, mob, new Vec3(0.0, 0.0, 1.0));
            } else {
                mob.calculateEntityAnimation(false);
                mob.setDeltaMovement(Vec3.ZERO);
            }
            return true;
        }
        travelWithInput(self, mob, input);
        return false;
    }

    private static void travelWithInput(ItemSteerable self, Mob mob, Vec3 input) {
        if (self instanceof Travel t) t.travelWithInput(input);
    }
}
