package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Mobs whose class runs the look and jump helpers itself; made without a constructor. */
public class OwnAi1710 {
    /** Replaces the game's AI, as a mod with its own tasks does. */
    public static class Replaced extends EntityCreature {
        public boolean helpers = true;
        public boolean jumps;

        public Replaced(World world) { super(world); }
        @Override public boolean isAIEnabled() { return true; }

        @Override
        public void updateAITasks() {
            if (!helpers) return;
            if (jumps) getJumpHelper().setJumping();
            getNavigator().onUpdateNavigation();
            getLookHelper().onUpdateLook();
            getJumpHelper().doJump();
        }
    }
}
