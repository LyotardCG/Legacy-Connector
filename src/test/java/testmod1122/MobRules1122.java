package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityArmorStand;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityShulker;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityDonkey;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_12_2.net.minecraft.world.Teleporter;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldServer;

/** Mobs of a mod for the rules of the game's classes they extend. */
public final class MobRules1122 {
    private MobRules1122() {}

    /** Turns every effect away and says so. */
    public static class Immune extends Monsters1122.Plain {
        public int asked;

        public Immune(World world) {
            super(world);
        }

        @Override
        public void addPotionEffect(PotionEffect effect) {
            asked++;
        }
    }

    /** Takes an effect at twice its strength. */
    public static class Sensitive extends Monsters1122.Plain {
        public Sensitive(World world) {
            super(world);
        }

        @Override
        public void addPotionEffect(PotionEffect effect) {
            super.addPotionEffect(new PotionEffect(effect.getPotion(), effect.getDuration(), effect.getAmplifier() + 1));
        }
    }

    public static class Shulker extends EntityShulker {
        public Shulker(World world) {
            super(world);
        }
    }

    public static class Guardian extends EntityGuardian {
        public Guardian(World world) {
            super(world);
        }
    }

    public static class Traveller extends Monsters1122.Plain {
        public Traveller(World world) {
            super(world);
        }

        public void enter(legacyconnector.v1_12_2.net.minecraft.util.EnumFacing direction) {
            teleportDirection = direction;
        }

        public legacyconnector.v1_12_2.net.minecraft.util.EnumFacing entered() {
            return teleportDirection;
        }
    }

    /** Three columns in its window, but room for more. */
    public static class Pack extends EntityDonkey {
        public Pack(World world) {
            super(world);
        }

        @Override
        public int getInventoryColumns() {
            return 3;
        }

        public void put(int slot, legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
            horseChest.setInventorySlotContents(slot, stack);
        }

        public legacyconnector.v1_12_2.net.minecraft.item.ItemStack at(int slot) {
            return horseChest.getStackInSlot(slot);
        }

        public void chest() {
            setChested(true);
            initHorseChest();
        }
    }

    public static class Stand extends EntityArmorStand {
        public Stand(World world) {
            super(world);
        }
    }

    /** Notes which way of placing it was asked for. */
    public static class Placer extends Teleporter {
        public final List<String> asked = new ArrayList<>();

        public Placer(WorldServer world) {
            super(world);
        }

        @Override
        public void placeInPortal(Entity entity, float yaw) {
            asked.add("portal");
        }

        @Override
        public boolean placeInExistingPortal(Entity entity, float yaw) {
            asked.add("existing");
            return false;
        }
    }
}
