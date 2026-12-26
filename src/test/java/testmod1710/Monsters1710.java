package testmod1710;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityBlaze;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityCaveSpider;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityCreeper;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityEnderman;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityGolem;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityPigZombie;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySkeleton;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySpider;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Mods' monsters that extend the game's; what they drop is written down instead of spawned. */
public final class Monsters1710 {
    private Monsters1710() {}

    /** What the last asked mob dropped. */
    public static final List<Item> DROPS = new ArrayList<>();

    private static EntityItem drop(Item item) {
        DROPS.add(item);
        return null;
    }

    public static class Spider extends EntitySpider {
        public Spider(World world) {
            super(world);
        }

        @Override
        public EntityItem dropItem(Item item, int count) {
            return drop(item);
        }
    }

    /** It names its own drop: the parent's extra ones still fall. */
    public static class SilkSpider extends Spider {
        public SilkSpider(World world) {
            super(world);
        }

        @Override
        public Item getDropItem() {
            return null;
        }
    }

    public static class CaveSpider extends EntityCaveSpider {
        public CaveSpider(World world) {
            super(world);
        }
    }

    public static class Zombie extends EntityZombie {
        public Zombie(World world) {
            super(world);
        }

        @Override
        public EntityItem dropItem(Item item, int count) {
            return drop(item);
        }
    }

    public static class PigZombie extends EntityPigZombie {
        public PigZombie(World world) {
            super(world);
        }
    }

    public static class Skeleton extends EntitySkeleton {
        public Skeleton(World world) {
            super(world);
        }

        @Override
        public EntityItem dropItem(Item item, int count) {
            return drop(item);
        }

        @Override
        public EntityItem entityDropItem(ItemStack stack, float offset) {
            return drop(stack.getItem());
        }
    }

    public static class Creeper extends EntityCreeper {
        public Creeper(World world) {
            super(world);
        }
    }

    public static class Blaze extends EntityBlaze {
        public Blaze(World world) {
            super(world);
        }

        @Override
        public EntityItem dropItem(Item item, int count) {
            return drop(item);
        }
    }

    public static class Golem extends EntityGolem {
        public int hits;

        public Golem(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            hits++;
            return false;
        }
    }

    public static class Enderman extends EntityEnderman {
        public int teleports;
        public int succeedsAt = 3;

        public Enderman(World world) {
            super(world);
        }

        @Override
        public boolean teleportRandomly() {
            return ++teleports == succeedsAt;
        }
    }
}
