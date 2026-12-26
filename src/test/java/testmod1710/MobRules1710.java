package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Mobs of a mod for the rules of the game's classes they extend. */
public final class MobRules1710 {
    private MobRules1710() {}

    /** Turns every effect away and says so. */
    public static class Immune extends EntityZombie {
        public int asked;

        public Immune(World world) {
            super(world);
        }

        @Override
        public void addPotionEffect(PotionEffect effect) {
            asked++;
        }
    }

    public static class Traveller extends EntityZombie {
        public Traveller(World world) {
            super(world);
        }

        public void enter(int direction) {
            teleportDirection = direction;
        }

        public int entered() {
            return teleportDirection;
        }
    }
}
