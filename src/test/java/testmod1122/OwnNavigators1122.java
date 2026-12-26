package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNavigate;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNavigateGround;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Navigators of mods; mobs made without a constructor. */
public class OwnNavigators1122 {
    public static class Walker extends EntityCreature {
        public PathNavigate own;
        public int steps;

        public Walker(World world) { super(world); }
        @Override public PathNavigate getNavigator() { return own; }
        @Override public void updateAITasks() { own.onUpdateNavigation(); getJumpHelper().doJump(); steps++; }
    }

    /** Decides itself when it may walk and when a point is reached, on the field as mods do. */
    public static class Tube extends PathNavigateGround {
        public boolean inTube, broken, givesUp;
        public int followed;

        public Tube(EntityLiving entity, World world) { super(entity, world); }
        @Override public boolean canNavigate() { return inTube; }
        @Override public legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d getEntityPosition() { return legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d.ZERO; }

        @Override
        public void pathFollow() {
            followed++;
            if (broken) throw new IllegalStateException("no tube");
            currentPath.incrementPathIndex();
            if (givesUp) currentPath = null;
        }
    }

    public static class Plain extends PathNavigateGround {
        public Plain(EntityLiving entity, World world) { super(entity, world); }
    }
}
