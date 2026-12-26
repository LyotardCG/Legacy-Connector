package org.kylebeep.legacyconnector.v1_12_2.entity;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * The modern navigations of the mobs hosted as 1.12.2. {@code PathFinder.findPath} of 1.9.4, 1.10.2, 1.11.2 and 1.12.2 ends a search after 200 places,
 * whatever the mob; the modern game allows 16 for each block of the mob's follow range. Old tasks ask for a path to a place they may not reach at every
 * third tick, and such a search always goes to its end: a mob with a range of 28 looked at 448 places each time. A mob with a short range gave up earlier
 * than it used to. 1.8.9 has no such count (its search ends at the target or when no place is left), so a 1.8.9 mob keeps what the modern game allows.
 */
final class Navigation1122 {
    /** The count in {@code PathFinder.findPath(PathPoint, PathPoint, float)} of 1.9.4 to 1.12.2; both games count the same way. */
    static final int PLACES = 200;

    private Navigation1122() {
    }

    /** Asks for the mob's version at each search: the navigation is made in the constructor of the mob, before its legacy object is known. */
    static class Search extends PathFinder {
        private final int offered;

        Search(NodeEvaluator evaluator, int offered) {
            super(evaluator, PLACES);
            this.offered = offered;
        }

        @Override
        public Path findPath(PathNavigationRegion region, Mob mob, Set<BlockPos> targets, float range, int accuracy, float multiplier) {
            // the game multiplies PLACES by this and cuts the fraction off
            if (sourceVersion(mob).startsWith("1.8")) multiplier *= (offered + 0.5F) / PLACES;
            return super.findPath(region, mob, targets, range, accuracy, multiplier);
        }

        String sourceVersion(Mob mob) {
            return mob instanceof MobHost1122 host && host.mcc$legacy() != null ? LegacyCallers.sourceVersion(host.mcc$legacy().getClass()) : "";
        }
    }

    static class Ground extends GroundPathNavigation {
        Ground(Mob mob, Level level) {
            super(mob, level);
        }

        @Override
        protected PathFinder createPathFinder(int places) {
            super.createPathFinder(places); // chooses the node evaluator
            return new Search(nodeEvaluator, places);
        }
    }

    static class Flying extends FlyingPathNavigation {
        Flying(Mob mob, Level level) {
            super(mob, level);
        }

        @Override
        protected PathFinder createPathFinder(int places) {
            super.createPathFinder(places);
            return new Search(nodeEvaluator, places);
        }
    }

    static class Water extends WaterBoundPathNavigation {
        Water(Mob mob, Level level) {
            super(mob, level);
        }

        @Override
        protected PathFinder createPathFinder(int places) {
            super.createPathFinder(places);
            return new Search(nodeEvaluator, places);
        }
    }
}
