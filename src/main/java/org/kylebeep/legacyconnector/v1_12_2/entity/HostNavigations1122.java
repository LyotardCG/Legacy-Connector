package org.kylebeep.legacyconnector.v1_12_2.entity;

import java.util.function.BooleanSupplier;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNavigate;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.Level;

/**
 * The game's navigations of a hosted mob, which ask the mob's 1.12.2 navigator where a mod decides: whether the mob can follow its path right now
 * ({@code canNavigate}) and when a point of the path is reached or may be skipped ({@code pathFollow}). They search as {@link Navigation1122} says.
 */
public final class HostNavigations1122 {
    private HostNavigations1122() {}

    public static PathNavigation ground(Mob mob, Level level) {
        return new Navigation1122.Ground(mob, level) {
            @Override
            protected boolean canUpdatePath() {
                return canNavigate(this.mob, super::canUpdatePath);
            }

            @Override
            protected void followThePath() {
                if (!followed(this.mob)) super.followThePath();
            }
        };
    }

    static FlyingPathNavigation flying(Mob mob, Level level) {
        return new Navigation1122.Flying(mob, level) {
            @Override
            protected boolean canUpdatePath() {
                return canNavigate(this.mob, super::canUpdatePath);
            }

            @Override
            protected void followThePath() {
                if (!followed(this.mob)) super.followThePath();
            }
        };
    }

    static WaterBoundPathNavigation water(Mob mob, Level level) {
        return new Navigation1122.Water(mob, level) {
            @Override
            protected boolean canUpdatePath() {
                return canNavigate(this.mob, super::canUpdatePath);
            }

            @Override
            protected void followThePath() {
                if (!followed(this.mob)) super.followThePath();
            }
        };
    }

    private static PathNavigate navigator(Mob mob) {
        return mob instanceof LivingHost1122 host && host.mcc$legacy() instanceof EntityLiving l ? l.getNavigator() : null;
    }

    private static boolean canNavigate(Mob mob, BooleanSupplier game) {
        PathNavigate navigator = navigator(mob);
        Boolean own = navigator == null ? null : navigator.mcc$canNavigate();
        return own != null ? own : game.getAsBoolean();
    }

    private static boolean followed(Mob mob) {
        PathNavigate navigator = navigator(mob);
        return navigator != null && navigator.mcc$follow();
    }
}
