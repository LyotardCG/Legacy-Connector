package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Mods' monsters of 1.12.2 that extend the game's and change nothing, unless said. */
public final class Monsters1122 {
    private Monsters1122() {}

    public static class Spider extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySpider {
        public Spider(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class CaveSpider extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityCaveSpider {
        public CaveSpider(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class Zombie extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie {
        public Zombie(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.item.ItemStack getSkullDrop() {
            return super.getSkullDrop();
        }
    }

    public static class PigZombie extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityPigZombie {
        public PigZombie(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.item.ItemStack getSkullDrop() {
            return super.getSkullDrop();
        }
    }

    public static class Husk extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityHusk {
        public Husk(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.item.ItemStack getSkullDrop() {
            return super.getSkullDrop();
        }
    }

    public static class Skeleton extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySkeleton {
        public Skeleton(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class WitherSkeleton extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityWitherSkeleton {
        public WitherSkeleton(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class Creeper extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityCreeper {
        public Creeper(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class Enderman extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityEnderman {
        public Enderman(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }

        public int teleports;

        /** The third place it tries is free. */
        @Override
        public boolean teleportRandomly() {
            return ++teleports == 3;
        }
    }

    public static class Blaze extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityBlaze {
        public Blaze(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class Ghast extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGhast {
        public Ghast(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class Silverfish extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySilverfish {
        public Silverfish(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class Endermite extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityEndermite {
        public Endermite(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class Witch extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityWitch {
        public Witch(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }

        @Override
        public float applyPotionDamageCalculations(legacyconnector.v1_12_2.net.minecraft.util.DamageSource source, float amount) {
            return super.applyPotionDamageCalculations(source, amount);
        }
    }

    /** Its own answer goes before the parent's. */
    public static class WalkingSpider extends Spider {
        public WalkingSpider(World world) {
            super(world);
        }

        @Override
        public boolean isOnLadder() {
            return false;
        }
    }

    /** Extends no monster of the game. */
    public static class Plain extends legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature {
        public Plain(World world) {
            super(world);
        }
    }

    public static class Wither extends legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityWither {
        public Wither(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class Vex extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityVex {
        public Vex(World world) {
            super(world);
        }

        public int points() {
            return experienceValue;
        }
    }

    public static class ZombieVillager extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombieVillager {
        public ZombieVillager(World world) {
            super(world);
        }
    }

    public static class Vindicator extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityVindicator {
        public Vindicator(World world) {
            super(world);
        }
    }
}
