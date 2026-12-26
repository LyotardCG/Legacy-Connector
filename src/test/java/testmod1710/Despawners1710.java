package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityGolem;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityChicken;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityOcelot;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityWolf;

/** Mods' mobs that leave {@code canDespawn} to the game's class. Only allocated by the test: a mob's constructor needs a world. */
public final class Despawners1710 {
    private Despawners1710() {}

    public static class Golem extends EntityGolem {
        private Golem() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }
    }

    public static class Villager extends EntityVillager {
        private Villager() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }
    }

    public static class Zombie extends EntityZombie {
        public boolean cured;

        private Zombie() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public boolean isConverting() {
            return cured;
        }
    }

    public static class Wolf extends EntityWolf {
        public boolean tamed;
        public boolean angry;

        @Override
        public boolean isAngry() {
            return angry;
        }

        private Wolf() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public boolean isTamed() {
            return tamed;
        }
    }

    public static class Ocelot extends EntityOcelot {
        public boolean tamed;

        private Ocelot() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public boolean isTamed() {
            return tamed;
        }
    }

    public static class Chicken extends EntityChicken {
        private Chicken() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }
    }
}
