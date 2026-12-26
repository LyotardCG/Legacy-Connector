package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's mob that works out what it holds. */
public class OwnHand1710 extends EntityCreature {
    public ItemStack tool;

    public OwnHand1710(World world) {
        super(world);
    }

    @Override
    public ItemStack getHeldItem() {
        return tool;
    }
}
