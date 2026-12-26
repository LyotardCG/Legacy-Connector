package testmod1710;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemFood;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A player who only remembers the effects given; made without its constructor. */
public class Eater1710 extends EntityPlayer {
    public List<PotionEffect> effects;

    public Eater1710(World world) {
        super(world, null);
    }

    public static Eater1710 make() throws ReflectiveOperationException {
        var eater = org.kylebeep.legacyconnector.Allocated.of(Eater1710.class);
        eater.effects = new ArrayList<>();
        return eater;
    }

    @Override
    public void addPotionEffect(PotionEffect effect) {
        effects.add(effect);
    }

    @Override
    public boolean canCommandSenderUseCommand(int level, String command) {
        return false;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.ChunkCoordinates getPlayerCoordinates() {
        return null;
    }

    @Override
    public void addChatMessage(legacyconnector.v1_7_10.net.minecraft.util.IChatComponent message) {}

    public static class Food extends ItemFood {
        public Food() {
            super(4, false);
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
