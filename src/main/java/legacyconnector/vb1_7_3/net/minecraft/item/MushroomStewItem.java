package legacyconnector.vb1_7_3.net.minecraft.item;

/** Beta 1.7.3 {@code ItemSoup}: food that heals at once and leaves an empty bowl (281). */
public class MushroomStewItem extends FoodItem {
    public MushroomStewItem(int id, int healthRestored) {
        super(id, healthRestored, false);
    }

    @Override
    public ItemStack use(ItemStack stack, legacyconnector.vb1_7_3.net.minecraft.world.World world,
            legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity player) {
        super.use(stack, world, player);
        return new ItemStack(281, 1, 0);
    }
}
