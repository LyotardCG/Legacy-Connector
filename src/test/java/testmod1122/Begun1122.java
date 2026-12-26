package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's mobs whose own setHealth runs in the game's constructor, before their own fields are set. */
public final class Begun1122 {
    private Begun1122() {}

    /** Limits its health there. */
    public static class Weak extends EntityCreature {
        public static float asked;

        public Weak(World world) {
            super(world);
        }

        @Override
        public void setHealth(float health) {
            asked = health;
            super.setHealth(Math.min(health, 7.0F));
        }
    }

    /** Needs a field its own constructor sets. */
    public static class Early extends EntityCreature {
        private final float[] shown = new float[1];

        public Early(World world) {
            super(world);
        }

        @Override
        public void setHealth(float health) {
            shown[0] = health;
            super.setHealth(health);
        }
    }
}
