package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemFood;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A player who only remembers what is given; made without its constructor. */
public class Collector1122 extends EntityPlayer {
    public List<PotionEffect> effects;
    public List<Entity> picked;
    public int experience;
    public ItemStack held;

    public Collector1122(World world) {
        super(world, null);
    }

    public static Collector1122 make() throws ReflectiveOperationException {
        var player = org.kylebeep.legacyconnector.Allocated.of(Collector1122.class);
        player.effects = new ArrayList<>();
        player.picked = new ArrayList<>();
        player.held = ItemStack.EMPTY;
        return player;
    }

    @Override
    public void addPotionEffect(PotionEffect effect) {
        effects.add(effect);
    }

    @Override
    public void onItemPickup(Entity entity, int count) {
        picked.add(entity);
    }

    @Override
    public void addExperience(int amount) {
        experience += amount;
    }

    @Override
    public ItemStack getHeldItem(EnumHand hand) {
        return held;
    }

    @Override
    public ItemStack getItemStackFromSlot(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean isCreative() {
        return false;
    }

    public static class Food extends ItemFood {
        public Food() {
            super(4, 0.3F, false);
        }

        public void eaten(ItemStack stack, World world, EntityPlayer player) {
            onFoodEaten(stack, world, player);
        }
    }

    /** Takes the effect away: no super call. */
    public static class PlainFood extends Food {
        @Override
        public void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {}
    }
}
