package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Mods' animals and golems of 1.12.2 that extend the game's and change nothing. */
public final class Animals1122 {
    private Animals1122() {}

    public static class Cow extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityCow {
        public Cow(World world) {
            super(world);
        }
    }

    public static class Mooshroom extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityMooshroom {
        public Mooshroom(World world) {
            super(world);
        }
    }

    public static class Pig extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityPig {
        public Pig(World world) {
            super(world);
        }
    }

    public static class Sheep extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySheep {
        public Sheep(World world) {
            super(world);
        }
    }

    public static class Chicken extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityChicken {
        public Chicken(World world) {
            super(world);
        }
    }

    /** Low eyes, and it counts what its lead tells it. */
    public static class Kept extends legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature {
        public float eyes = 0.3F;
        public java.util.List<Float> distances = new java.util.ArrayList<>();

        public Kept(World world) {
            super(world);
        }

        @Override
        public float getEyeHeight() {
            return eyes;
        }

        @Override
        public void onLeashDistance(float distance) {
            distances.add(distance);
        }
    }

    public static class Villager extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityVillager {
        public Villager(World world) {
            super(world);
        }
    }

    public static class Wolf extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityWolf {
        public Wolf(World world) {
            super(world);
        }
    }

    public static class Ocelot extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityOcelot {
        public Ocelot(World world) {
            super(world);
        }
    }

    public static class PolarBear extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityPolarBear {
        public PolarBear(World world) {
            super(world);
        }
    }

    public static class IronGolem extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityIronGolem {
        public IronGolem(World world) {
            super(world);
        }
    }

    public static class Snowman extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySnowman {
        public Snowman(World world) {
            super(world);
        }
    }

    public static class Squid extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySquid {
        public Squid(World world) {
            super(world);
        }
    }

    public static class Rabbit extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit {
        public Rabbit(World world) {
            super(world);
        }
    }

    public static class Parrot extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityParrot {
        public Parrot(World world) {
            super(world);
        }
    }
}
