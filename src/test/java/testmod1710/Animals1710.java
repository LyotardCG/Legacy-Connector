package testmod1710;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityIronGolem;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySnowman;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityChicken;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityCow;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityOcelot;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntitySheep;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntitySquid;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityWolf;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Mods' animals, golems and villagers that extend the game's; what they drop is written down instead of spawned. */
public final class Animals1710 {
    private Animals1710() {}

    /** What the last asked mob dropped. */
    public static final List<Item> DROPS = new ArrayList<>();

    private static EntityItem drop(Item item) {
        DROPS.add(item);
        return null;
    }

    public static class Pig extends EntityPig {
        public Pig(World world) {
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

    public static class Cow extends EntityCow {
        public Cow(World world) {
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

    public static class Sheep extends EntitySheep {
        public Sheep(World world) {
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

    public static class Chicken extends EntityChicken {
        public Chicken(World world) {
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

    public static class Wolf extends EntityWolf {
        public Wolf(World world) {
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

    public static class Ocelot extends EntityOcelot {
        public Ocelot(World world) {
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

    public static class Horse extends EntityHorse {
        public Horse(World world) {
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

        public int hits;

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            hits++;
            return true;
        }

        public float charge() {
            return jumpPower;
        }
    }

    public static class Squid extends EntitySquid {
        public Squid(World world) {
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

    /** It counts what its lead tells it. */
    public static class Kept extends legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature {
        public java.util.List<Float> distances = new java.util.ArrayList<>();

        public Kept(World world) {
            super(world);
        }

        @Override
        public void func_142017_o(float distance) {
            distances.add(distance);
        }
    }

    public static class Villager extends EntityVillager {
        public Villager(World world) {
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

    public static class Snowman extends EntitySnowman {
        public Snowman(World world) {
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

    public static class IronGolem extends EntityIronGolem {
        public IronGolem(World world) {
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

    /** An animal of a mod that never switched the task AI on. */
    public static class Plain extends legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityAnimal {
        /** What {@code createChild} gives. */
        public legacyconnector.v1_7_10.net.minecraft.entity.EntityAgeable child;

        public Plain(World world) {
            super(world);
        }

        @Override
        public legacyconnector.v1_7_10.net.minecraft.entity.EntityAgeable createChild(legacyconnector.v1_7_10.net.minecraft.entity.EntityAgeable mate) {
            return child;
        }

        public legacyconnector.v1_7_10.net.minecraft.entity.Entity looksFor() {
            return findPlayerToAttack();
        }

        public void meets(legacyconnector.v1_7_10.net.minecraft.entity.Entity target, float distance) {
            hasAttacked = false;
            attackEntity(target, distance);
        }

        public boolean stops() {
            return hasAttacked;
        }

        public void flees(int ticks) {
            fleeingTick = ticks;
        }
    }

    /** Whose pet is on whose side is its owner's word. */
    public static class Owner extends Cow {
        public legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase friend;

        public Owner(World world) {
            super(world);
        }

        @Override
        public boolean isOnSameTeam(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase other) {
            return other == friend;
        }
    }

    public static class Pet extends Wolf {
        public legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase owner;

        public Pet(World world) {
            super(world);
        }

        @Override
        public legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase getOwner() {
            return owner;
        }
    }

    /** A creature without the task AI. */
    public static class Walker extends legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature {
        public Walker(World world) {
            super(world);
        }

        public void step() {
            updateEntityActionState();
        }
    }
}
