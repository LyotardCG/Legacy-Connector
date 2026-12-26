package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Mods' mobs that extend the game's and add nothing. */
public final class Saved1710 {
    private Saved1710() {}

    public static class Sheep extends legacyconnector.v1_7_10.net.minecraft.entity.passive.EntitySheep {
        public Sheep(World world) {
            super(world);
        }
    }

    public static class Wolf extends legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityWolf {
        public Wolf(World world) {
            super(world);
        }
    }

    public static class Pig extends legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig {
        public Pig(World world) {
            super(world);
        }
    }

    public static class Villager extends legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager {
        public Villager(World world) {
            super(world);
        }
    }

    public static class Zombie extends legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie {
        public Zombie(World world) {
            super(world);
        }
    }

    public static class PigZombie extends legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityPigZombie {
        public PigZombie(World world) {
            super(world);
        }
    }

    public static class Enderman extends legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityEnderman {
        public Enderman(World world) {
            super(world);
        }
    }

    public static class Horse extends legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse {
        public Horse(World world) {
            super(world);
        }
    }
}
